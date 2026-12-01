package lab.mocklocation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
    val currentOnPick by rememberUpdatedState(onPick)
    val lastAnimated = remember { mutableStateOf<Coordinates?>(null) }
    val mapViewState = remember { mutableStateOf<MapView?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewState.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewState.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(12.0)
                controller.setCenter(GeoPoint(39.908722, 116.397499)) // 默认北京
                overlays.add(
                    MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            currentOnPick(Coordinates(p.latitude, p.longitude))
                            return true
                        }
                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    }),
                )
                mapViewState.value = this
            }
        },
        update = { mapView ->
            val existing = mapView.overlays.firstOrNull { it is Marker } as? Marker
            if (target != null) {
                val marker = existing ?: Marker(mapView).apply {
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "目标点"
                    mapView.overlays.add(this)
                }
                val geo = GeoPoint(target.latitude, target.longitude)
                marker.position = geo
                if (lastAnimated.value != target) {
                    mapView.controller.animateTo(geo)
                    lastAnimated.value = target
                }
            } else {
                existing?.let { mapView.overlays.remove(it) }
                lastAnimated.value = null
            }
            mapView.invalidate()
        },
        onRelease = {
            it.onDetach()
            mapViewState.value = null
        },
    )
}
