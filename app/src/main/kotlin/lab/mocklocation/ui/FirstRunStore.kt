package lab.mocklocation.ui

import android.content.Context

class FirstRunStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isGuideCompleted(): Boolean = prefs.getBoolean(KEY_GUIDE_COMPLETED, false)

    fun markGuideCompleted() {
        prefs.edit().putBoolean(KEY_GUIDE_COMPLETED, true).apply()
    }

    private companion object {
        const val PREFS = "first_run"
        const val KEY_GUIDE_COMPLETED = "guide_completed"
    }
}
