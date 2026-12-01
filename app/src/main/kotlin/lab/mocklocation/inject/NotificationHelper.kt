package lab.mocklocation.inject

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import lab.mocklocation.MainActivity
import lab.mocklocation.core.ServiceCommand

object NotificationHelper {
    const val CHANNEL_ID = "mock_location"
    const val NOTIFICATION_ID = 1

    fun ensureChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "模拟定位", NotificationManager.IMPORTANCE_LOW),
            )
    }

    fun buildNotification(context: Context, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            context, 1, ServiceIntents.intentFor(context, ServiceCommand.Stop),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("模拟定位运行中")
            .setContentText(text)
            .setContentIntent(openIntent)
            .addAction(0, "停止", stopIntent)
            .setOngoing(true)
            .build()
    }
}
