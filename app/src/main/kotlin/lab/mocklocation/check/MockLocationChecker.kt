package lab.mocklocation.check

import android.app.AppOpsManager
import android.content.Context
import android.os.Process

/** 检查本应用是否已被选为系统"模拟位置信息应用"。 */
class MockLocationChecker(private val context: Context) {

    fun isMockLocationApp(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        return ops.unsafeCheckOpNoThrow(
            "android:mock_location", Process.myUid(), context.packageName,
        ) == AppOpsManager.MODE_ALLOWED
    }
}
