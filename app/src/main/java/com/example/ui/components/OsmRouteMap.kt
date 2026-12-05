package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.model.RoutePoint
import com.example.ui.theme.CyberMint
import com.example.ui.theme.InkMuted
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfaceStroke
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import android.graphics.drawable.GradientDrawable

/**
 * Dark-mode OpenStreetMap live & summary route map powered by osmdroid.
 * Works with zero API keys and automatically caches visited tiles offline in app cacheDir.
 */
@Composable
fun OsmRouteMap(
    routePoints: List<RoutePoint>,
    currentLocation: RoutePoint?,
    followUser: Boolean = true,
    fitBoundsToRoute: Boolean = false,
    recenterTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val darkTileFilter = remember {
        // Dark athletic tactical inversion + slight green-slate tint for readability
        val matrix = ColorMatrix(
            floatArrayOf(
                -0.88f, 0f, 0f, 0f, 232f,
                0f, -0.84f, 0f, 0f, 238f,
                0f, 0f, -0.88f, 0f, 234f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ColorMatrixColorFilter(matrix)
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 4.0
            maxZoomLevel = 19.5
            overlayManager.tilesOverlay.setColorFilter(darkTileFilter)
            overlayManager.tilesOverlay.loadingBackgroundColor = ObsidianVoid.toArgb()
            overlayManager.tilesOverlay.loadingLineColor = SurfaceStroke.toArgb()
            controller.setZoom(16.5)
            // Default initial camera center until first GPS fix arrives
            controller.setCenter(GeoPoint(28.6139, 77.2090))
        }
    }

    val lastTriggerRef = remember { intArrayOf(-1) }
    val hasCenteredInitially = remember { booleanArrayOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(modifier = modifier.background(ObsidianVoid)) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { mv ->
                mv.overlays.clear()

                val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }

                if (geoPoints.size >= 2) {
                    // Outer neon glow halo polyline
                    val haloLine = Polyline(mv).apply {
                        setPoints(geoPoints)
                        outlinePaint.color = NeonVolt.copy(alpha = 0.30f).toArgb()
                        outlinePaint.strokeWidth = 22f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    // Main vivid neon route line
                    val mainLine = Polyline(mv).apply {
                        setPoints(geoPoints)
                        outlinePaint.color = NeonVolt.toArgb()
                        outlinePaint.strokeWidth = 10f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                    }
                    mv.overlays.add(haloLine)
                    mv.overlays.add(mainLine)

                    // Start marker
                    val startMarker = Marker(mv).apply {
                        position = geoPoints.first()
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "Start"
                        icon = createDotDrawable(
                            fillArgb = CyberMint.toArgb(),
                            strokeArgb = ObsidianVoid.toArgb(),
                            sizePx = 28
                        )
                    }
                    mv.overlays.add(startMarker)
                }

                // Current or finish position dot
                val focusGeo = currentLocation?.let { GeoPoint(it.latitude, it.longitude) }
                    ?: geoPoints.lastOrNull()

                if (focusGeo != null) {
                    val liveMarker = Marker(mv).apply {
                        position = focusGeo
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = if (fitBoundsToRoute) "Finish" else "You"
                        icon = createDotDrawable(
                            fillArgb = NeonVolt.toArgb(),
                            strokeArgb = android.graphics.Color.WHITE,
                            sizePx = 36
                        )
                    }
                    mv.overlays.add(liveMarker)

                    if (fitBoundsToRoute && geoPoints.size >= 2) {
                        val box = BoundingBox.fromGeoPointsSafe(geoPoints)
                        mv.post {
                            if (mv.width > 0 && mv.height > 0) {
                                mv.zoomToBoundingBox(box, false, 96)
                            }
                        }
                    } else if (followUser || !hasCenteredInitially[0] || lastTriggerRef[0] != recenterTrigger) {
                        hasCenteredInitially[0] = true
                        lastTriggerRef[0] = recenterTrigger
                        mv.controller.animateTo(focusGeo)
                        if (mv.zoomLevelDouble < 15.0) {
                            mv.controller.setZoom(16.8)
                        }
                    }
                }

                mv.invalidate()
            }
        )

        // Subtle OSM Attribution Tag
        Text(
            text = "© OpenStreetMap",
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ObsidianVoid.copy(alpha = 0.72f))
                .border(0.5.dp, SurfaceStroke, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun createDotDrawable(fillArgb: Int, strokeArgb: Int, sizePx: Int): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillArgb)
        setStroke((sizePx * 0.18f).toInt().coerceAtLeast(3), strokeArgb)
        setSize(sizePx, sizePx)
    }
}
