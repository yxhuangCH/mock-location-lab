package lab.mocklocation.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 进程内状态总线:服务写入,UI/悬浮窗订阅。 */
object InjectionStateStore {
    private val _state = MutableStateFlow<InjectionState>(InjectionState.Idle)
    val state: StateFlow<InjectionState> = _state.asStateFlow()

    fun publish(newState: InjectionState) {
        _state.value = newState
    }
}
