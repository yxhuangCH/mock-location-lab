package lab.mocklocation.check

import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.Process

/** 检查本应用是否已被选为系统"模拟位置信息应用"。 */
class MockLocationChecker(private val context: Context) {

    fun isMockLocationApp(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(
                "android:mock_location", Process.myUid(), context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(
                "android:mock_location", Process.myUid(), context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
