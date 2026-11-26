package lab.mocklocation.inject

import android.content.Context
import lab.mocklocation.core.Coordinates

/** SharedPreferences 持久化:最后注入点 + 是否在注入(用于进程被杀后恢复)。 */
class TargetStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(target: Coordinates) {
        prefs.edit()
            .putLong(KEY_LAT, target.latitude.toRawBits())
            .putLong(KEY_LNG, target.longitude.toRawBits())
            .apply()
    }

    fun load(): Coordinates? {
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LNG)) return null
        val lat = Double.fromBits(prefs.getLong(KEY_LAT, 0L))
        val lng = Double.fromBits(prefs.getLong(KEY_LNG, 0L))
        return runCatching { Coordinates(lat, lng) }.getOrNull()
    }

    fun setInjecting(injecting: Boolean) {
        prefs.edit().putBoolean(KEY_INJECTING, injecting).apply()
    }

    fun wasInjecting(): Boolean = prefs.getBoolean(KEY_INJECTING, false)

    private companion object {
        const val PREFS = "mock_target"
        const val KEY_LAT = "lat_bits"
        const val KEY_LNG = "lng_bits"
        const val KEY_INJECTING = "injecting"
    }
}
