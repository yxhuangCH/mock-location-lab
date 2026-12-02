package lab.mocklocation.inject

import android.content.Context
import lab.mocklocation.core.Coordinates
import lab.mocklocation.core.Favorite
import org.json.JSONArray
import org.json.JSONObject

class FavoritesStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<Favorite> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                runCatching {
                    val name = if (item.isNull(KEY_NAME)) null else item.getString(KEY_NAME)
                    val coordinates = Coordinates(
                        Double.fromBits(item.getLong(KEY_LAT)),
                        Double.fromBits(item.getLong(KEY_LNG)),
                    )
                    add(Favorite(name, coordinates))
                }
            }
        }
    }

    fun save(items: List<Favorite>) {
        val array = JSONArray()
        items.forEach { favorite ->
            array.put(
                JSONObject()
                    .put(KEY_NAME, favorite.customName ?: JSONObject.NULL)
                    .put(KEY_LAT, favorite.coordinates.latitude.toRawBits())
                    .put(KEY_LNG, favorite.coordinates.longitude.toRawBits()),
            )
        }
        prefs.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    private companion object {
        const val PREFS = "favorite_addresses"
        const val KEY_ITEMS = "items"
        const val KEY_NAME = "name"
        const val KEY_LAT = "lat_bits"
        const val KEY_LNG = "lng_bits"
    }
}
