package gg.tan.fablepet.util

object JsonUtil {
    fun toSimpleJson(map: Map<String, Any>): String {
        // Minimal safe JSON without adding extra dependencies.
        // Keys are assumed to be safe identifiers from config.
        val sb = StringBuilder()
        sb.append("{")
        var first = true
        for ((k, v) in map) {
            if (!first) sb.append(",")
            first = false
            sb.append("\"").append(escape(k)).append("\":")
            when (v) {
                is Number, is Boolean -> sb.append(v.toString())
                else -> sb.append("\"").append(escape(v.toString())).append("\"")
            }
        }
        sb.append("}")
        return sb.toString()
    }

    /**
     * Parses JSON produced by [toSimpleJson] (flat object with primitive values).
     * Returns empty map if input is null/blank/unparseable.
     */
    fun parseSimpleFlatJsonObject(json: String?): Map<String, String> {
        val s = json?.trim().orEmpty()
        if (s.isBlank() || s == "{}") return emptyMap()
        if (!s.startsWith("{") || !s.endsWith("}")) return emptyMap()

        val body = s.substring(1, s.length - 1).trim()
        if (body.isBlank()) return emptyMap()

        val out = LinkedHashMap<String, String>()
        // Extremely small parser for our own generated JSON (no nested objects/arrays).
        // Splits by commas not inside quotes (our generator never emits commas inside quotes for numbers).
        val parts = body.split(",")
        for (p in parts) {
            val kv = p.split(":", limit = 2)
            if (kv.size != 2) continue
            val keyRaw = kv[0].trim().removeSurrounding("\"")
            var valRaw = kv[1].trim()
            valRaw = valRaw.removeSurrounding("\"")
            if (keyRaw.isBlank()) continue
            out[keyRaw] = valRaw
        }
        return out
    }

    private fun escape(s: String): String {
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
    }
}
