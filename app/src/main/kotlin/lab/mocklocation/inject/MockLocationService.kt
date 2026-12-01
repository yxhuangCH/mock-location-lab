package lab.mocklocation.inject

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import lab.mocklocation.core.Coordinates
import lab.mocklocation.core.Effect
import lab.mocklocation.core.InjectionEvent
import lab.mocklocation.core.InjectionState
import lab.mocklocation.core.InjectionStateMachine
import lab.mocklocation.core.InjectionStateStore
import lab.mocklocation.core.ServiceCommand
import lab.mocklocation.overlay.OverlayController

/** 前台注入服务:接收命令 Intent,由纯函数状态机驱动,副作用在本类执行。 */
class MockLocationService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val stateMachine = InjectionStateMachine()

    private lateinit var locationManager: LocationManager
    private lateinit var injector: LocationInjector
    private lateinit var targetStore: TargetStore
    private lateinit var overlay: OverlayController

    private var loopJob: Job? = null
    private var state: InjectionState = InjectionState.Idle
    @Volatile private var target: Coordinates? = null

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LocationManager::class.java)
        injector = LocationInjector(locationManager)
        targetStore = TargetStore(this)
        overlay = OverlayController(this)
        target = targetStore.load()
        NotificationHelper.ensureChannel(this)
        if (targetStore.wasInjecting()) {
            if (target != null) {
                dispatch(InjectionEvent.Start) // 进程被杀后自动恢复注入
            } else {
                targetStore.setInjecting(false) // 脏标记:无目标可恢复,清除
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (val command = ServiceIntents.commandFrom(intent)) {
            null -> Unit // 系统以 null intent 重启服务:onCreate 已恢复
            ServiceCommand.Start -> dispatch(InjectionEvent.Start)
            ServiceCommand.Stop -> {
                dispatch(InjectionEvent.Stop)
                if (state is InjectionState.Idle) stopSelf()
            }
            is ServiceCommand.Update -> {
                target = command.target
                targetStore.save(command.target)
                dispatch(InjectionEvent.Update(command.target))
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        loopJob?.cancel()
        overlay.destroy()
        runCatching { injector.unregister() }
        targetStore.setInjecting(false)
        if (state !is InjectionState.Error) {
            InjectionStateStore.publish(InjectionState.Idle)
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dispatch(event: InjectionEvent) {
        val (newState, effects) = stateMachine.reduce(state, event)
        state = newState
        InjectionStateStore.publish(newState)
        effects.forEach(::execute)
    }

    private fun execute(effect: Effect) {
        when (effect) {
            Effect.RegisterProviders -> registerProviders()
            Effect.UnregisterProviders -> {
                injector.unregister()
                targetStore.setInjecting(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
            }
            Effect.StartLoop -> startLoop()
            Effect.StopLoop -> {
                loopJob?.cancel()
                loopJob = null
                overlay.hide()
            }
            is Effect.Retarget -> Unit // target 已在 onStartCommand 更新并持久化
        }
    }

    private fun registerProviders() {
        val effectiveTarget = target ?: DEFAULT_TARGET
        target = effectiveTarget
        targetStore.save(effectiveTarget)
        // 先进入前台,避免注册失败时 startForegroundService 超时崩溃
        startForegroundNotification()
        overlay.show()
        try {
            val health = injector.register()
            dispatch(InjectionEvent.StartSucceeded(health, effectiveTarget))
        } catch (e: SecurityException) {
            android.util.Log.w("MockLocationService", "mock location app not selected", e)
            dispatch(InjectionEvent.StartFailed(InjectionState.Reason.NEED_MOCK_APP))
            stopSelf()
        }
    }

    private fun startLoop() {
        targetStore.setInjecting(true)
        loopJob = scope.launch {
            while (isActive) {
                if (!locationManager.isLocationEnabled) {
                    dispatch(InjectionEvent.LocationTurnedOff)
                    break
                }
                target?.let { t ->
                    val results = injector.inject(t)
                    if (results[LocationManager.GPS_PROVIDER] == false) {
                        android.util.Log.w("MockLocationService", "gps provider write failed")
                    }
                }
                dispatch(InjectionEvent.WriteTick(System.currentTimeMillis()))
                delay(1_000)
            }
        }
    }

    private fun startForegroundNotification() {
        val notification = NotificationHelper.buildNotification(this, target?.toString() ?: "")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID, notification)
        }
    }

    private companion object {
        val DEFAULT_TARGET = Coordinates(39.908722, 116.397499) // 北京·天安门
    }
}
