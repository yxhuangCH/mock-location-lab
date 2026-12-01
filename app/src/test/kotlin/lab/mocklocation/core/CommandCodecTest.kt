package lab.mocklocation.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandCodecTest {

    @Test fun `start 编解码往返`() {
        assertEquals(ServiceCommand.Start, CommandCodec.decode(CommandCodec.encode(ServiceCommand.Start)))
    }

    @Test fun `stop 编解码往返`() {
        assertEquals(ServiceCommand.Stop, CommandCodec.decode(CommandCodec.encode(ServiceCommand.Stop)))
    }

    @Test fun `update 编解码往返且坐标无损`() {
        val command = ServiceCommand.Update(Coordinates(39.908722, 116.397499))
        assertEquals(command, CommandCodec.decode(CommandCodec.encode(command)))
    }

    @Test fun `update 坐标超界 decode 返回 null`() {
        assertNull(CommandCodec.decode(mapOf("action" to "update", "lat" to "91", "lng" to "0")))
    }

    @Test fun `update 缺分量 decode 返回 null`() {
        assertNull(CommandCodec.decode(mapOf("action" to "update", "lat" to "39.9")))
    }

    @Test fun `未知 action 与空 map 返回 null`() {
        assertNull(CommandCodec.decode(mapOf("action" to "bogus")))
        assertNull(CommandCodec.decode(emptyMap()))
    }
}
