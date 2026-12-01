package lab.mocklocation.core

/**
 * 纯函数状态机:reduce 只返回 (新状态, 副作用清单),不执行任何 Android 操作。
 * 副作用对消费方是幂等的(例如 StopLoop 可能在循环未运行时到达,消费方需容忍);
 * 未匹配的 (state, event) 组合会被拒绝,状态与副作用保持不变。
 */
class InjectionStateMachine {

    fun reduce(state: InjectionState, event: InjectionEvent): Pair<InjectionState, List<Effect>> = when {
        state is InjectionState.Idle && event is InjectionEvent.Start ->
            InjectionState.Starting to listOf(Effect.RegisterProviders)

        state is InjectionState.Error && event is InjectionEvent.Start ->
            InjectionState.Starting to listOf(Effect.RegisterProviders)

        state is InjectionState.Starting && event is InjectionEvent.StartSucceeded ->
            InjectionState.Injecting(event.target, event.providers, null) to listOf(Effect.StartLoop)

        state is InjectionState.Starting && event is InjectionEvent.StartFailed ->
            InjectionState.Error(event.reason) to listOf(Effect.UnregisterProviders)

        state is InjectionState.Starting && event is InjectionEvent.LocationTurnedOff ->
            InjectionState.Error(InjectionState.Reason.LOCATION_OFF) to
                listOf(Effect.UnregisterProviders)

        state is InjectionState.Starting && event is InjectionEvent.Stop ->
            InjectionState.Idle to listOf(Effect.UnregisterProviders)

        state is InjectionState.Injecting && event is InjectionEvent.Update ->
            state.copy(target = event.target) to listOf(Effect.Retarget(event.target))

        state is InjectionState.Injecting && event is InjectionEvent.WriteTick ->
            state.copy(lastWriteEpochMs = event.epochMs) to emptyList()

        state is InjectionState.Injecting && event is InjectionEvent.LocationTurnedOff ->
            InjectionState.Error(InjectionState.Reason.LOCATION_OFF) to
                listOf(Effect.StopLoop, Effect.UnregisterProviders)

        event is InjectionEvent.Stop && state !is InjectionState.Idle ->
            InjectionState.Idle to listOf(Effect.StopLoop, Effect.UnregisterProviders)

        else -> state to emptyList() // 非法迁移:拒绝,不变
    }
}
