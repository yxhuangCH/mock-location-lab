package lab.mocklocation.inject

import android.app.Service
import android.content.Intent
import android.os.IBinder

/** Task 7 将替换为完整实现;当前仅为让 ServiceIntents 编译通过的占位。 */
class MockLocationService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
