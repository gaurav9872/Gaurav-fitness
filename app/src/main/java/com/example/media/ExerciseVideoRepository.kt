package com.example.media

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.CoachExercise
import com.example.model.VisualPoseType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "ExerciseVideoRepo"

/**
 * CC0-1.0 Public Domain real human demonstration video catalog (`namnq/workout-free-videos`).
 * All clips are 1280x720 H.264 seamless MP4 loops legally free for commercial Play Store use.
 */
private const val CDN_BASE_URL = "https://cdn.jsdelivr.net/gh/namnq/workout-free-videos@v2.0.0/"
private const val MANIFEST_URL = "${CDN_BASE_URL}data/exercises.json"

data class CatalogVideoEntry(
    val slug: String,
    val name: String,
    val videoPath: String,
    val searchTokens: String
) {
    val fullUrl: String
        get() = if (videoPath.startsWith("http")) videoPath else "$CDN_BASE_URL${videoPath.trimStart('/')}"
}

data class ResolvedExerciseVideo(
    val poseType: VisualPoseType,
    val slug: String,
    val remoteUrl: String,
    val localFile: File?,
    val isCachedOffline: Boolean,
    val sourceTitle: String
) {
    val playbackUri: Uri
        get() = if (isCachedOffline && localFile != null && localFile.exists()) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse(remoteUrl)
        }
}

data class VideoCacheSummary(
    val cachedFileCount: Int = 0,
    val totalCacheMb: Double = 0.0,
    val activeDownloads: Set<VisualPoseType> = emptySet(),
    val cachedSlugs: Set<String> = emptySet(),
    val manifestLoaded: Boolean = false
)

class ExerciseVideoRepository(context: Context) {

    private val appContext = context.applicationContext
    private val manifestFile = File(appContext.filesDir, "ga_cc0_exercise_videos.json")
    private val videoCacheDir = File(appContext.cacheDir, "ga_exercise_videos").apply { mkdirs() }
    private val manifestMutex = Mutex()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var catalogEntries: List<CatalogVideoEntry> = emptyList()

    private val _cacheSummary = MutableStateFlow(VideoCacheSummary())
    val cacheSummary: StateFlow<VideoCacheSummary> = _cacheSummary.asStateFlow()

    init {
        loadCachedManifestSync()
        refreshCacheSummary()
    }

    private fun loadCachedManifestSync() {
        if (manifestFile.exists() && manifestFile.length() > 100L) {
            runCatching {
                val parsed = parseManifestJson(manifestFile.readText())
                if (parsed.isNotEmpty()) {
                    catalogEntries = parsed
                }
            }
        }
    }

    suspend fun ensureManifestLoaded(): Boolean = withContext(Dispatchers.IO) {
        if (catalogEntries.isNotEmpty()) {
            refreshCacheSummary()
            return@withContext true
        }
        manifestMutex.withLock {
            if (catalogEntries.isNotEmpty()) return@withLock true
            val request = Request.Builder()
                .url(MANIFEST_URL)
                .header("Accept", "application/json")
                .build()
            runCatching {
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use false
                    val body = response.body?.string().orEmpty()
                    val parsed = parseManifestJson(body)
                    if (parsed.isNotEmpty()) {
                        catalogEntries = parsed
                        manifestFile.writeText(body)
                        refreshCacheSummary()
                        true
                    } else {
                        false
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Unable to fetch CC0 exercise manifest (offline?): ${err.localizedMessage}")
            }.getOrDefault(false)
        }
    }

    suspend fun resolveVideo(poseType: VisualPoseType): ResolvedExerciseVideo = withContext(Dispatchers.IO) {
        ensureManifestLoaded()
        val matched = matchCatalogEntry(poseType)
        val slug = matched?.slug ?: fallbackSlugFor(poseType)
        val url = matched?.fullUrl ?: "${CDN_BASE_URL}media/video/$slug.mp4"
        val title = matched?.name ?: poseType.name.replace('_', ' ').lowercase(Locale.US)
        val file = cacheFileForSlug(slug)
        val cached = file.exists() && file.length() > 10_000L
        ResolvedExerciseVideo(
            poseType = poseType,
            slug = slug,
            remoteUrl = url,
            localFile = if (cached) file else null,
            isCachedOffline = cached,
            sourceTitle = title
        )
    }

    fun isCachedNow(poseType: VisualPoseType): Boolean {
        val slug = matchCatalogEntry(poseType)?.slug ?: fallbackSlugFor(poseType)
        val file = cacheFileForSlug(slug)
        return file.exists() && file.length() > 10_000L
    }

    suspend fun cacheVideoForOffline(poseType: VisualPoseType): Result<ResolvedExerciseVideo> = withContext(Dispatchers.IO) {
        _cacheSummary.update { it.copy(activeDownloads = it.activeDownloads + poseType) }
        try {
            val resolved = resolveVideo(poseType)
            if (resolved.isCachedOffline) {
                return@withContext Result.success(resolved)
            }
            val dest = cacheFileForSlug(resolved.slug)
            val tmp = File(videoCacheDir, "${resolved.slug}.mp4.tmp")
            val req = Request.Builder().url(resolved.remoteUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Video download failed (HTTP ${resp.code})"))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Empty video response"))
                body.byteStream().use { input ->
                    FileOutputStream(tmp).use { out ->
                        input.copyTo(out)
                    }
                }
            }
            if (tmp.exists() && tmp.length() > 10_000L) {
                if (dest.exists()) dest.delete()
                tmp.renameTo(dest)
                refreshCacheSummary()
                Result.success(
                    resolved.copy(localFile = dest, isCachedOffline = true)
                )
            } else {
                tmp.delete()
                Result.failure(IllegalStateException("Downloaded clip was incomplete"))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to cache exercise video $poseType: ${e.localizedMessage}")
            Result.failure(e)
        } finally {
            _cacheSummary.update { it.copy(activeDownloads = it.activeDownloads - poseType) }
        }
    }

    suspend fun cacheRoutineVideos(exercises: List<CoachExercise>): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val uniquePoses = exercises.map { it.poseType }.distinct()
        var ok = 0
        for (pose in uniquePoses) {
            if (cacheVideoForOffline(pose).isSuccess) {
                ok += 1
            }
        }
        ok to uniquePoses.size
    }

    fun isPoseCachedOffline(poseType: VisualPoseType): Boolean {
        val slug = matchCatalogEntry(poseType)?.slug ?: fallbackSlugFor(poseType)
        val file = cacheFileForSlug(slug)
        return file.exists() && file.length() > 10_000L
    }

    suspend fun clearAllCachedVideos() = withContext(Dispatchers.IO) {
        videoCacheDir.listFiles()?.forEach { it.delete() }
        refreshCacheSummary()
    }

    private fun refreshCacheSummary() {
        val files = videoCacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".mp4") && it.length() > 10_000L }.orEmpty()
        val bytes = files.sumOf { it.length() }
        val slugs = files.map { it.name.removeSuffix(".mp4") }.toSet()
        _cacheSummary.update {
            it.copy(
                cachedFileCount = files.size,
                totalCacheMb = bytes / (1024.0 * 1024.0),
                cachedSlugs = slugs,
                manifestLoaded = catalogEntries.isNotEmpty()
            )
        }
    }

    private fun cacheFileForSlug(slug: String): File {
        val safe = slug.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(videoCacheDir, "$safe.mp4")
    }

    private fun parseManifestJson(raw: String): List<CatalogVideoEntry> {
        val trimmed = raw.trim()
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("exercises") ?: obj.optJSONArray("data") ?: JSONArray()
            }
            else -> return emptyList()
        }

        val list = mutableListOf<CatalogVideoEntry>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val slug = item.optString("slug").ifBlank { item.optString("id") }.trim()
            val name = extractEnglishName(item)
            val videoPath = extractVideoPath(item, slug)
            if (slug.isBlank() || videoPath.isBlank()) continue
            val tokenSource = buildString {
                append(slug).append(' ')
                append(name).append(' ')
                append(item.optString("category")).append(' ')
                append(item.optString("equipment")).append(' ')
                append(item.optJSONArray("muscles")?.toString().orEmpty()).append(' ')
                append(item.optJSONArray("primaryMuscles")?.toString().orEmpty()).append(' ')
                append(item.optJSONArray("tags")?.toString().orEmpty())
            }.lowercase(Locale.US)
            list.add(
                CatalogVideoEntry(
                    slug = slug,
                    name = name.ifBlank { slug.replace('-', ' ') },
                    videoPath = videoPath,
                    searchTokens = tokenSource
                )
            )
        }
        return list
    }

    private fun extractEnglishName(item: JSONObject): String {
        val nameObj = item.optJSONObject("name")
        if (nameObj != null) {
            return nameObj.optString("en").ifBlank { nameObj.optString("en-US") }
        }
        return item.optString("name").ifBlank { item.optString("title") }
    }

    private fun extractVideoPath(item: JSONObject, slug: String): String {
        val videoObj = item.optJSONObject("video")
        if (videoObj != null) {
            val p = videoObj.optString("path").ifBlank { videoObj.optString("url") }
            if (p.isNotBlank()) return p
        }
        val direct = item.optString("video").ifBlank { item.optString("videoUrl") }
        if (direct.endsWith(".mp4")) return direct
        return if (slug.isNotBlank()) "media/video/$slug.mp4" else ""
    }

    private fun matchCatalogEntry(poseType: VisualPoseType): CatalogVideoEntry? {
        val entries = catalogEntries
        if (entries.isEmpty()) return null
        val keywords = keywordsFor(poseType)

        var best: CatalogVideoEntry? = null
        var bestScore = -1
        for (entry in entries) {
            var score = 0
            for ((idx, kw) in keywords.withIndex()) {
                val weight = (keywords.size - idx) * 4
                if (entry.slug.contains(kw)) score += weight * 3
                else if (entry.searchTokens.contains(kw)) score += weight
            }
            if (score > bestScore) {
                bestScore = score
                best = entry
            }
        }
        return if (bestScore > 0) best else entries.firstOrNull()
    }

    private fun keywordsFor(poseType: VisualPoseType): List<String> = when (poseType) {
        VisualPoseType.SQUAT -> listOf("bodyweight-squat", "squat", "goblet", "quad")
        VisualPoseType.SPLIT_SQUAT -> listOf("split-squat", "bulgarian", "lunge", "quad")
        VisualPoseType.WALKING_LUNGE -> listOf("walking-lunge", "lunge", "reverse-lunge", "leg")
        VisualPoseType.GLUTE_BRIDGE -> listOf("glute-bridge", "hip-thrust", "bridge", "glute")
        VisualPoseType.CALF_RAISE -> listOf("calf-raise", "calf", "heel")
        VisualPoseType.WALL_SIT -> listOf("wall-sit", "squat", "isometric", "quad")
        VisualPoseType.PLANK -> listOf("forearm-plank", "plank", "core", "abs")
        VisualPoseType.SIDE_PLANK -> listOf("side-plank", "plank", "oblique", "core")
        VisualPoseType.DEAD_BUG -> listOf("dead-bug", "hollow", "core", "abs", "crunch")
        VisualPoseType.BIRD_DOG -> listOf("bird-dog", "superman", "back-extension", "core")
        VisualPoseType.BICYCLE_CRUNCH -> listOf("bicycle", "crunch", "russian-twist", "abs")
        VisualPoseType.MOUNTAIN_CLIMBER -> listOf("mountain-climber", "climber", "burpee", "plank", "cardio")
        VisualPoseType.LEG_RAISE -> listOf("leg-raise", "hanging-leg", "knee-raise", "abs")
        VisualPoseType.PUSH_UP -> listOf("push-up", "pushup", "chest", "press")
        VisualPoseType.SUPERMAN_HOLD -> listOf("superman", "back-extension", "hyperextension", "back")
        VisualPoseType.HIGH_KNEES -> listOf("high-knees", "jumping-jack", "skip", "cardio", "lunge")
        VisualPoseType.BUTT_KICKS -> listOf("butt-kick", "jumping-jack", "cardio", "squat")
        VisualPoseType.LEG_SWINGS -> listOf("leg-swing", "hip", "hamstring", "stretch", "mobility")
        VisualPoseType.HIP_CIRCLES -> listOf("hip-circle", "hip-opener", "hip", "mobility", "stretch")
        VisualPoseType.ANKLE_MOBILITY -> listOf("ankle", "calf", "mobility", "stretch")
        VisualPoseType.QUAD_STRETCH -> listOf("quad-stretch", "stretch", "mobility", "lunge")
        VisualPoseType.CALF_STRETCH -> listOf("calf-stretch", "calf", "stretch", "mobility")
        VisualPoseType.HAMSTRING_STRETCH -> listOf("hamstring-stretch", "hamstring", "romanian", "stretch", "mobility")
        VisualPoseType.HIP_FLEXOR_STRETCH -> listOf("hip-flexor", "stretch", "lunge", "mobility")
        VisualPoseType.GLUTE_FIGURE_FOUR -> listOf("pigeon", "glute-stretch", "glute", "stretch", "mobility")
        VisualPoseType.CHILD_POSE_BREATH -> listOf("child-pose", "cat-cow", "cobra", "stretch", "mobility", "recovery")
    }

    private fun fallbackSlugFor(poseType: VisualPoseType): String = when (poseType) {
        VisualPoseType.SQUAT, VisualPoseType.WALL_SIT -> "barbell-back-squat"
        VisualPoseType.PUSH_UP -> "push-up"
        VisualPoseType.PLANK, VisualPoseType.SIDE_PLANK, VisualPoseType.MOUNTAIN_CLIMBER -> "plank"
        VisualPoseType.WALKING_LUNGE, VisualPoseType.SPLIT_SQUAT, VisualPoseType.HIP_FLEXOR_STRETCH -> "lunge"
        VisualPoseType.GLUTE_BRIDGE -> "glute-bridge"
        else -> "barbell-back-squat"
    }
}
