package lab.mocklocation.core

data class Favorite(val customName: String?, val coordinates: Coordinates) {
    val displayName: String
        get() = customName?.takeIf { it.isNotBlank() } ?: coordinates.toString()
}

enum class FavoriteAddOutcome {
    ADDED,
    NO_TARGET,
    DUPLICATE,
    FULL,
}

data class FavoriteAddResult(
    val items: List<Favorite>,
    val outcome: FavoriteAddOutcome,
)

object Favorites {
    const val MAX_SIZE = 10

    fun add(
        current: List<Favorite>,
        target: Coordinates?,
        rawName: String,
    ): FavoriteAddResult {
        if (target == null) return FavoriteAddResult(current, FavoriteAddOutcome.NO_TARGET)
        if (current.any { it.coordinates == target }) {
            return FavoriteAddResult(current, FavoriteAddOutcome.DUPLICATE)
        }
        if (current.size >= MAX_SIZE) return FavoriteAddResult(current, FavoriteAddOutcome.FULL)

        val name = rawName.trim().ifEmpty { null }
        return FavoriteAddResult(current + Favorite(name, target), FavoriteAddOutcome.ADDED)
    }

    fun remove(current: List<Favorite>, coordinates: Coordinates): List<Favorite> =
        current.filterNot { it.coordinates == coordinates }
}
