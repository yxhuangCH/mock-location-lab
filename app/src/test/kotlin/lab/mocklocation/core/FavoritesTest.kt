package lab.mocklocation.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FavoritesTest {

    private val target = Coordinates(23.118869, 113.320643)

    @Test fun `无当前目标时拒绝收藏`() {
        val result = Favorites.add(emptyList(), null, "公司")

        assertEquals(FavoriteAddOutcome.NO_TARGET, result.outcome)
        assertEquals(emptyList<Favorite>(), result.items)
    }

    @Test fun `收藏名称去除首尾空白`() {
        val result = Favorites.add(emptyList(), target, "  公司  ")

        assertEquals(FavoriteAddOutcome.ADDED, result.outcome)
        assertEquals(listOf(Favorite("公司", target)), result.items)
        assertEquals("公司", result.items.single().displayName)
    }

    @Test fun `空白名称使用坐标作为显示名称`() {
        listOf("", " ", "\t\n").forEach { name ->
            val result = Favorites.add(emptyList(), target, name)

            assertEquals(FavoriteAddOutcome.ADDED, result.outcome)
            assertNull(result.items.single().customName)
            assertEquals("23.118869, 113.320643", result.items.single().displayName)
        }
    }

    @Test fun `相同坐标使用不同名称仍判定为重复`() {
        val current = listOf(Favorite("家", target))

        val result = Favorites.add(current, target, "公司")

        assertEquals(FavoriteAddOutcome.DUPLICATE, result.outcome)
        assertEquals(current, result.items)
    }

    @Test fun `相同名称可以收藏不同坐标`() {
        val current = listOf(Favorite("办公点", target))

        val result = Favorites.add(current, target.copy(latitude = 23.2), "办公点")

        assertEquals(FavoriteAddOutcome.ADDED, result.outcome)
        assertEquals(2, result.items.size)
    }

    @Test fun `第十个可以收藏但第十一个被拒绝`() {
        val nine = (1..9).map { Favorite(null, coordinates(it)) }

        val tenth = Favorites.add(nine, coordinates(10), "十")
        val eleventh = Favorites.add(tenth.items, coordinates(11), "十一")

        assertEquals(FavoriteAddOutcome.ADDED, tenth.outcome)
        assertEquals(Favorites.MAX_SIZE, tenth.items.size)
        assertEquals(FavoriteAddOutcome.FULL, eleventh.outcome)
        assertEquals(tenth.items, eleventh.items)
        assertEquals(coordinates(1), eleventh.items.first().coordinates)
    }

    @Test fun `满额时重复坐标优先提示重复`() {
        val ten = (1..Favorites.MAX_SIZE).map { Favorite(null, coordinates(it)) }

        val result = Favorites.add(ten, coordinates(1), "重复")

        assertEquals(FavoriteAddOutcome.DUPLICATE, result.outcome)
        assertEquals(ten, result.items)
    }

    @Test fun `删除一个收藏且不修改输入列表`() {
        val other = target.copy(latitude = 23.2)
        val current = mutableListOf(Favorite("家", target), Favorite("公司", other))
        val snapshot = current.toList()

        val result = Favorites.remove(current, target)

        assertEquals(listOf(Favorite("公司", other)), result)
        assertEquals(snapshot, current)
    }

    @Test fun `删除最后一项和不存在项`() {
        val current = listOf(Favorite(null, target))

        assertEquals(emptyList<Favorite>(), Favorites.remove(current, target))
        assertEquals(current, Favorites.remove(current, target.copy(latitude = 23.2)))
    }

    private fun coordinates(index: Int) = Coordinates(23.0 + index * 0.001, 113.0)
}
