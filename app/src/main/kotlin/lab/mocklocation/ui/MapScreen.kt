package lab.mocklocation.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import lab.mocklocation.core.Coordinates
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

@Composable
fun MapScreen(
    target: Coordinates?,
    onPick: (Coordinates) -> Unit,
    modifier: Modifier = Modifier,
) {
    var marker by remember { mutableStateOf<Marker?>(null) }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(12.0)
                controller.setCenter(GeoPoint(39.908722, 116.397499)) // 默认北京
                overlays.add(
                    MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            onPick(Coordinates(p.latitude, p.longitude))
                            return true
                        }
                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    }),
                )
            }
        },
        update = { mapView ->
            marker?.let { mapView.overlays.remove(it) }
            marker = null
            if (target != null) {
                val newMarker = Marker(mapView).apply {
                    position = GeoPoint(target.latitude, target.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "目标点"
                }
                mapView.overlays.add(newMarker)
                marker = newMarker
                mapView.controller.animateTo(GeoPoint(target.latitude, target.longitude))
            }
            mapView.invalidate()
        },
    )
}
