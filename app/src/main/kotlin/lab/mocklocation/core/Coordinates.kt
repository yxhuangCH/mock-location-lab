package lab.mocklocation.core

import java.util.Locale

/** 经纬度值对象。lat ∈ [-90, 90],lng ∈ [-180, 180]。 */
data class Coordinates(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude out of range: $latitude" }
        require(longitude in -180.0..180.0) { "longitude out of range: $longitude" }
    }

    override fun toString(): String = String.format(Locale.US, "%.6f, %.6f", latitude, longitude)

    companion object {
        private val SEPARATORS = charArrayOf(',', ' ', '　', ';', '；')
        private val PAIR =
            Regex("(?<![\\d.])(-?\\d{1,2}(?:\\.\\d+)?)[\\s,，；　]+(-?\\d{1,3}(?:\\.\\d+)?)(?![\\d.])")

        /** 解析恰好两个分量的文本为 "lat, lng";非法返回 null。 */
        fun parse(text: String): Coordinates? {
            val tokens = text.trim()
                .replace('，', ',')
                .split(*SEPARATORS)
                .filter { it.isNotBlank() }
            if (tokens.size != 2) return null
            val lat = tokens[0].toDoubleOrNull() ?: return null
            val lng = tokens[1].toDoubleOrNull() ?: return null
            return runCatching { Coordinates(lat, lng) }.getOrNull()
        }

        /** 从任意文本(如剪贴板)提取第一对合法坐标;数值非法的候选会被跳过。 */
        fun extract(text: String): Coordinates? {
            for (match in PAIR.findAll(text)) {
                val lat = match.groupValues[1].toDoubleOrNull() ?: continue
                val lng = match.groupValues[2].toDoubleOrNull() ?: continue
                val candidate = runCatching { Coordinates(lat, lng) }.getOrNull()
                if (candidate != null) return candidate
            }
            return null
        }
    }
}
