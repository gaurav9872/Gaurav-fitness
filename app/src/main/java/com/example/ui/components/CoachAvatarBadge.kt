package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import java.io.File
import java.io.FileOutputStream

/**
 * Persists a user-selected coach photo (from zero-permission Android Photo Picker) into private
 * internal app storage so the exact face and identity remain crisp offline across app restarts.
 */
object CoachAvatarStorage {
    fun persistPickedPhoto(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "coach_avatar").apply { mkdirs() }
            // Clean previous avatar files so storage stays tidy
            dir.listFiles()?.forEach { it.delete() }
            val destFile = File(dir, "gaurav_coach_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
        }.getOrNull()
    }
}

/**
 * Official Gaurav Agnihotri Fitness Coach Avatar badge.
 * Displays the user's exact selected coach photo when set, with a clean GA Runner emblem fallback
 * and optional camera badge to pick/update the official coach photo via Android Photo Picker.
 */
@Composable
fun CoachAvatarBadge(
    avatarPath: String,
    size: Dp = 48.dp,
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val avatarFile = remember(avatarPath) {
        if (avatarPath.isNotBlank()) File(avatarPath).takeIf { it.exists() && it.length() > 0L } else null
    }

    Box(
        modifier = modifier
            .size(size)
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(ObsidianVoid)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(NeonVolt, CyberMint)),
                    shape = CircleShape
                )
                .padding(2.dp)
                .clip(CircleShape)
                .background(ElevatedCard),
            contentAlignment = Alignment.Center
        ) {
            if (avatarFile != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(avatarFile)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Gaurav Agnihotri Official Fitness Coach Avatar",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.ga_runner_icon_fg_1796437796980),
                    contentDescription = "GA Runner Coach Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.34f).coerceAtLeast(18.dp))
                    .clip(CircleShape)
                    .background(NeonVolt)
                    .border(1.5.dp, ObsidianVoid, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = "Set Gaurav Agnihotri Coach Photo",
                    tint = OnNeonDark,
                    modifier = Modifier.size((size * 0.2f).coerceAtLeast(11.dp))
                )
            }
        }
    }
}
