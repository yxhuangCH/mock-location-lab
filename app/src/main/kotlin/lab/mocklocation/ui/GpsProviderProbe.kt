package lab.mocklocation.ui

import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GpsProviderProbe(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val locationManager = remember { context.getSystemService(LocationManager::class.java) }
    var lastLocation by remember { mutableStateOf<Location?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(locationManager) {
        val listener = LocationListener { location ->
            lastLocation = location
            error = null
        }
        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                0L,
                0f,
                listener,
                Looper.getMainLooper(),
            )
        } catch (e: SecurityException) {
            error = "定位权限不可用: ${e.message}"
        } catch (e: IllegalArgumentException) {
            error = "GPS provider 不可用: ${e.message}"
        }
        onDispose { locationManager.removeUpdates(listener) }
    }

    Column(modifier) {
        Spacer(Modifier.height(8.dp))
        Text("原生 GPS 探针（不经过融合定位）", style = MaterialTheme.typography.titleSmall)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val location = lastLocation
        if (location != null) {
            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(location.time))
            Text(
                "原始坐标: ${String.format(Locale.US, "%.6f, %.6f", location.latitude, location.longitude)}",
            )
            Text("provider: ${location.provider} · isMock: ${location.isMock} · $time")
        } else if (error == null) {
            Text("等待系统 GPS_PROVIDER 回调…", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
