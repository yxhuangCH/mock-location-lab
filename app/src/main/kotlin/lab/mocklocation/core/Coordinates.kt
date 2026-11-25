package lab.mocklocation.core

/** 经纬度值对象。lat ∈ [-90, 90],lng ∈ [-180, 180]。 */
data class Coordinates(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude out of range: $latitude" }
        require(longitude in -180.0..180.0) { "longitude out of range: $longitude" }
    }

    override fun toString(): String = "%.6f, %.6f".format(latitude, longitude)

    companion object {
        private val SEPARATORS = charArrayOf(',', ' ', '　', ';', '；')
        private val PAIR = Regex("(-?\\d{1,2}(?:\\.\\d+)?)[\\s,，]+(-?\\d{1,3}(?:\\.\\d+)?)")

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

        /** 从任意文本(如剪贴板)提取第一对合法坐标。 */
        fun extract(text: String): Coordinates? {
            val match = PAIR.find(text) ?: return null
            val lat = match.groupValues[1].toDoubleOrNull() ?: return null
            val lng = match.groupValues[2].toDoubleOrNull() ?: return null
            return runCatching { Coordinates(lat, lng) }.getOrNull()
        }
    }
}
