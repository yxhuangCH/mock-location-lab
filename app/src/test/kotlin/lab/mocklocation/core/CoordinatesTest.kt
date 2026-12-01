package lab.mocklocation.core

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoordinatesTest {

    @Test fun `parse 标准十进制`() {
        assertEquals(Coordinates(39.9087, 116.3975), Coordinates.parse("39.9087, 116.3975"))
    }

    @Test fun `parse 支持全角逗号与空白分隔`() {
        assertEquals(Coordinates(39.9087, 116.3975), Coordinates.parse("39.9087，116.3975"))
        assertEquals(Coordinates(39.9087, 116.3975), Coordinates.parse("39.9087 116.3975"))
        assertEquals(Coordinates(39.9087, 116.3975), Coordinates.parse("39.9087；116.3975"))
    }

    @Test fun `parse 纬度超界拒绝`() {
        assertNull(Coordinates.parse("91.0, 116.0"))
        assertNull(Coordinates.parse("-90.1, 116.0"))
    }

    @Test fun `parse 经度超界拒绝`() {
        assertNull(Coordinates.parse("39.0, 181.0"))
        assertNull(Coordinates.parse("39.0, -180.1"))
    }

    @Test fun `parse 边界值通过`() {
        assertEquals(Coordinates(90.0, 180.0), Coordinates.parse("90, 180"))
        assertEquals(Coordinates(-90.0, -180.0), Coordinates.parse("-90, -180"))
    }

    @Test fun `parse 非数字与分量数不符拒绝`() {
        assertNull(Coordinates.parse("abc"))
        assertNull(Coordinates.parse("39.9"))
        assertNull(Coordinates.parse("39.9, 116.4, 10"))
        assertNull(Coordinates.parse(""))
    }

    @Test fun `extract 从杂乱文本提取第一对坐标`() {
        assertEquals(
            Coordinates(39.908722, 116.397499),
            Coordinates.extract("天安门: 39.908722, 116.397499 附近"),
        )
    }

    @Test fun `extract 无坐标返回 null`() {
        assertNull(Coordinates.extract("没有坐标"))
    }

    @Test fun `extract 跳过非法候选继续匹配`() {
        assertEquals(
            Coordinates(39.9, 116.4),
            Coordinates.extract("精度 99, 999 坐标 39.9, 116.4"),
        )
    }

    @Test fun `extract 不匹配长数字串的子串`() {
        assertNull(Coordinates.extract("123.45, 67.89"))
    }

    @Test fun `extract 支持全角分号分隔`() {
        assertEquals(
            Coordinates(39.908722, 116.397499),
            Coordinates.extract("位置 39.908722；116.397499"),
        )
    }

    @Test fun `toString 输出六位小数`() {
        assertEquals("39.908722, 116.397499", Coordinates(39.908722, 116.397499).toString())
    }

    @Test fun `toString 不受默认语言环境影响`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("39.908722, 116.397499", Coordinates(39.908722, 116.397499).toString())
        } finally {
            Locale.setDefault(previous)
        }
    }
}
