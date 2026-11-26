package lab.mocklocation.inject

import android.content.Context
import android.content.Intent
import lab.mocklocation.core.CommandCodec
import lab.mocklocation.core.ServiceCommand

/** ServiceCommand ↔ Intent 桥接(extras 为字符串键值,由 CommandCodec 保证协议)。 */
object ServiceIntents {
    const val EXTRA_PREFIX = "lab.mocklocation.extra."

    fun intentFor(context: Context, command: ServiceCommand): Intent {
        val intent = Intent(context, MockLocationService::class.java)
        CommandCodec.encode(command).forEach { (key, value) ->
            intent.putExtra(EXTRA_PREFIX + key, value)
        }
        return intent
    }

    fun commandFrom(intent: Intent?): ServiceCommand? {
        intent ?: return null
        val map = buildMap {
            intent.extras?.keySet()?.forEach { key ->
                if (key.startsWith(EXTRA_PREFIX)) {
                    intent.extras?.getString(key)?.let { put(key.removePrefix(EXTRA_PREFIX), it) }
                }
            }
        }
        return CommandCodec.decode(map)
    }
}
