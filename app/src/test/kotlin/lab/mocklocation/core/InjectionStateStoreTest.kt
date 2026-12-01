package lab.mocklocation.core

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class InjectionStateStoreTest {

    @Test fun `publish 后订阅者读到新状态`() = runTest {
        val state = InjectionState.Injecting(Coordinates(1.0, 2.0), emptyMap(), null)
        InjectionStateStore.publish(state)
        assertEquals(state, InjectionStateStore.state.first())
    }

    @Test fun `连续 publish 读到最新值`() = runTest {
        InjectionStateStore.publish(InjectionState.Idle)
        InjectionStateStore.publish(InjectionState.Starting)
        assertEquals(InjectionState.Starting, InjectionStateStore.state.first())
    }
}
