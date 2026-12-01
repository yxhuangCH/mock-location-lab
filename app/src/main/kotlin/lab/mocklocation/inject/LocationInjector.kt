package lab.mocklocation.inject

import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import lab.mocklocation.core.Coordinates
import lab.mocklocation.core.ProviderHealth

/** LocationManager 测试提供器封装:注册/注入/注销。 */
class LocationInjector(private val locationManager: LocationManager) {

    private val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    private val registered = mutableListOf<String>()

    /**
     * 注册并启用测试提供器,返回各 provider 健康度。
     * gps 必须成功,否则注销全部并抛 SecurityException。
     * 本应用未被选为"模拟位置信息应用"时同样抛 SecurityException。
     */
    fun register(): Map<String, ProviderHealth> {
        check(registered.isEmpty()) { "test providers already registered" }
        val result = linkedMapOf<String, ProviderHealth>()
        for (provider in providers) {
            val ok = runCatching {
                locationManager.addTestProvider(
                    provider, false, provider == LocationManager.GPS_PROVIDER, false, false,
                    true, true, true, Criteria.POWER_LOW, Criteria.ACCURACY_FINE,
                )
                locationManager.setTestProviderEnabled(provider, true)
            }.isSuccess
            if (ok) registered.add(provider)
            result[provider] = if (ok) ProviderHealth.HEALTHY else ProviderHealth.UNAVAILABLE
        }
        if (result[LocationManager.GPS_PROVIDER] != ProviderHealth.HEALTHY) {
            unregister()
            throw SecurityException("gps test provider unavailable")
        }
        return result
    }

    /** 向所有已注册 provider 写入一次目标坐标,返回各 provider 是否写入成功。 */
    fun inject(target: Coordinates): Map<String, Boolean> {
        val now = System.currentTimeMillis()
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        val result = linkedMapOf<String, Boolean>()
        for (provider in registered) {
            val location = Location(provider).apply {
                latitude = target.latitude
                longitude = target.longitude
                altitude = 0.0
                accuracy = 5f
                speed = 0f
                bearing = 0f
                time = now
                elapsedRealtimeNanos = nowNanos
            }
            result[provider] = runCatching { locationManager.setTestProviderLocation(provider, location) }.isSuccess
        }
        return result
    }

    fun unregister() {
        for (provider in registered) {
            runCatching { locationManager.setTestProviderEnabled(provider, false) }
            runCatching { locationManager.removeTestProvider(provider) }
        }
        registered.clear()
    }
}
