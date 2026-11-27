package lab.mocklocation.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InjectionStateMachineTest {

    private val machine = InjectionStateMachine()
    private val target = Coordinates(39.9, 116.4)
    private val healthy = mapOf("gps" to ProviderHealth.HEALTHY)

    @Test fun `idle 收到 start 进入 starting 并注册 provider`() {
        val (state, effects) = machine.reduce(InjectionState.Idle, InjectionEvent.Start)
        assertEquals(InjectionState.Starting, state)
        assertEquals(listOf(Effect.RegisterProviders), effects)
    }

    @Test fun `starting 成功进入 injecting 并启动循环`() {
        val (state, effects) = machine.reduce(
            InjectionState.Starting, InjectionEvent.StartSucceeded(healthy, target),
        )
        assertTrue(state is InjectionState.Injecting)
        assertEquals(target, (state as InjectionState.Injecting).target)
        assertEquals(listOf(Effect.StartLoop), effects)
    }

    @Test fun `starting 失败进入 error 并注销 provider`() {
        val (state, effects) = machine.reduce(
            InjectionState.Starting,
            InjectionEvent.StartFailed(InjectionState.Reason.NEED_MOCK_APP),
        )
        assertEquals(InjectionState.Error(InjectionState.Reason.NEED_MOCK_APP), state)
        assertEquals(listOf(Effect.UnregisterProviders), effects)
    }

    @Test fun `injecting 收到 update 更换目标并保持注入`() {
        val injecting = InjectionState.Injecting(target, healthy, null)
        val newTarget = Coordinates(31.2, 121.5)
        val (state, effects) = machine.reduce(injecting, InjectionEvent.Update(newTarget))
        assertEquals(newTarget, (state as InjectionState.Injecting).target)
        assertEquals(listOf(Effect.Retarget(newTarget)), effects)
    }

    @Test fun `injecting 收到 write tick 只更新时间戳无副作用`() {
        val injecting = InjectionState.Injecting(target, healthy, null)
        val (state, effects) = machine.reduce(injecting, InjectionEvent.WriteTick(123L))
        assertEquals(123L, (state as InjectionState.Injecting).lastWriteEpochMs)
        assertTrue(effects.isEmpty())
    }

    @Test fun `injecting 收到 stop 回到 idle 并停止循环注销 provider`() {
        val injecting = InjectionState.Injecting(target, healthy, null)
        val (state, effects) = machine.reduce(injecting, InjectionEvent.Stop)
        assertEquals(InjectionState.Idle, state)
        assertEquals(listOf(Effect.StopLoop, Effect.UnregisterProviders), effects)
    }

    @Test fun `error 收到 stop 回到 idle`() {
        val (state, effects) = machine.reduce(
            InjectionState.Error(InjectionState.Reason.NEED_MOCK_APP), InjectionEvent.Stop,
        )
        assertEquals(InjectionState.Idle, state)
        assertEquals(listOf(Effect.StopLoop, Effect.UnregisterProviders), effects)
    }

    @Test fun `injecting 收到定位关闭进入 error 并停止循环注销`() {
        val injecting = InjectionState.Injecting(target, healthy, null)
        val (state, effects) = machine.reduce(injecting, InjectionEvent.LocationTurnedOff)
        assertEquals(InjectionState.Error(InjectionState.Reason.LOCATION_OFF), state)
        assertEquals(listOf(Effect.StopLoop, Effect.UnregisterProviders), effects)
    }

    @Test fun `starting 收到定位关闭进入 error 并注销 provider`() {
        val (state, effects) = machine.reduce(InjectionState.Starting, InjectionEvent.LocationTurnedOff)
        assertEquals(InjectionState.Error(InjectionState.Reason.LOCATION_OFF), state)
        assertEquals(listOf(Effect.UnregisterProviders), effects)
    }

    @Test fun `starting 收到 stop 回到 idle 只注销 provider`() {
        val (state, effects) = machine.reduce(InjectionState.Starting, InjectionEvent.Stop)
        assertEquals(InjectionState.Idle, state)
        assertEquals(listOf(Effect.UnregisterProviders), effects)
    }

    @Test fun `非法迁移被拒绝且状态与副作用为空`() {
        val (state, effects) = machine.reduce(InjectionState.Idle, InjectionEvent.Update(target))
        assertEquals(InjectionState.Idle, state)
        assertTrue(effects.isEmpty())
    }

    @Test fun `error 收到 start 重试进入 starting 并注册 provider`() {
        val (state, effects) = machine.reduce(
            InjectionState.Error(InjectionState.Reason.LOCATION_OFF), InjectionEvent.Start,
        )
        assertEquals(InjectionState.Starting, state)
        assertEquals(listOf(Effect.RegisterProviders), effects)
    }
}
