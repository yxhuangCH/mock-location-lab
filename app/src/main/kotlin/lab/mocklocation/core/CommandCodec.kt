package lab.mocklocation.core

/** ServiceCommand ↔ Map<String,String> 编解码(Android 无关;Intent 桥接在 ServiceIntents)。 */
object CommandCodec {
    private const val KEY_ACTION = "action"
    private const val KEY_LAT = "lat"
    private const val KEY_LNG = "lng"
    private const val ACTION_START = "start"
    private const val ACTION_STOP = "stop"
    private const val ACTION_UPDATE = "update"

    fun encode(command: ServiceCommand): Map<String, String> = when (command) {
        ServiceCommand.Start -> mapOf(KEY_ACTION to ACTION_START)
        ServiceCommand.Stop -> mapOf(KEY_ACTION to ACTION_STOP)
        is ServiceCommand.Update -> mapOf(
            KEY_ACTION to ACTION_UPDATE,
            KEY_LAT to command.target.latitude.toString(),
            KEY_LNG to command.target.longitude.toString(),
        )
    }

    fun decode(extras: Map<String, String>): ServiceCommand? = when (extras[KEY_ACTION]) {
        ACTION_START -> ServiceCommand.Start
        ACTION_STOP -> ServiceCommand.Stop
        ACTION_UPDATE -> {
            val lat = extras[KEY_LAT]?.toDoubleOrNull() ?: return null
            val lng = extras[KEY_LNG]?.toDoubleOrNull() ?: return null
            runCatching { Coordinates(lat, lng) }.getOrNull()?.let(ServiceCommand::Update)
        }
        else -> null
    }
}
