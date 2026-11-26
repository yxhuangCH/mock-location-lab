package lab.mocklocation.core

enum class ProviderHealth { HEALTHY, UNAVAILABLE }

/** 注入状态。providers 键为 LocationManager provider 名("gps"/"network")。 */
sealed interface InjectionState {
    data object Idle : InjectionState
    data object Starting : InjectionState
    data class Injecting(
        val target: Coordinates,
        val providers: Map<String, ProviderHealth>,
        val lastWriteEpochMs: Long?,
    ) : InjectionState
    data class Error(val reason: Reason) : InjectionState

    enum class Reason { NEED_MOCK_APP, PROVIDER_FAILED, LOCATION_OFF }
}

sealed interface InjectionEvent {
    data object Start : InjectionEvent
    data class StartSucceeded(
        val providers: Map<String, ProviderHealth>,
        val target: Coordinates,
    ) : InjectionEvent
    data class StartFailed(val reason: InjectionState.Reason) : InjectionEvent
    data class Update(val target: Coordinates) : InjectionEvent
    data class WriteTick(val epochMs: Long) : InjectionEvent
    data object Stop : InjectionEvent
    data object LocationTurnedOff : InjectionEvent
}

sealed interface Effect {
    data object RegisterProviders : Effect
    data object UnregisterProviders : Effect
    data object StartLoop : Effect
    data object StopLoop : Effect
    data class Retarget(val target: Coordinates) : Effect
}
