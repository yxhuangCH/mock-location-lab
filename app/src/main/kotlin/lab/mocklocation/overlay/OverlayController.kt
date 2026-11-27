package lab.mocklocation.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import lab.mocklocation.core.InjectionState
import lab.mocklocation.core.InjectionStateStore

/** 悬浮状态指示:可拖动文本 chip,订阅状态总线。权限不足时静默不显示。 */
class OverlayController(private val context: Context) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var view: TextView? = null
    private var collectorJob: Job? = null

    fun canDraw(): Boolean = Settings.canDrawOverlays(context)

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (view != null || !canDraw()) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 300
        }

        val chip = TextView(context).apply {
            setBackgroundColor(0xCC222222.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(24, 12, 24, 12)
            text = "模拟定位待机"
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        chip.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = params.x; startY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - downX).toInt()
                    params.y = startY + (event.rawY - downY).toInt()
                    windowManager.updateViewLayout(chip, params)
                    true
                }
                else -> false
            }
        }

        windowManager.addView(chip, params)
        view = chip
        collectorJob = scope.launch {
            InjectionStateStore.state.collectLatest { state ->
                chip.text = when (state) {
                    is InjectionState.Injecting -> "注入中 ${state.target}"
                    is InjectionState.Error -> "错误: ${state.reason}"
                    InjectionState.Starting -> "启动中…"
                    InjectionState.Idle -> "模拟定位待机"
                }
            }
        }
    }

    fun hide() {
        collectorJob?.cancel()
        collectorJob = null
        view?.let { windowManager.removeView(it) }
        view = null
    }

    fun destroy() {
        hide()
        scope.cancel()
    }
}
