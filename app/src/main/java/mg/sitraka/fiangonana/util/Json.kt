package mg.sitraka.fiangonana.util

import org.json.JSONArray
import org.json.JSONObject

object Json {
    fun toJson(v: Any?): Any? = when (v) {
        null -> JSONObject.NULL
        is Map<*, *> -> JSONObject().also { o -> v.forEach { (k, value) -> o.put(k.toString(), toJson(value)) } }
        is Iterable<*> -> JSONArray().also { a -> v.forEach { a.put(toJson(it)) } }
        is Number, is Boolean, is String -> v
        else -> v.toString()
    }

    fun fromJson(v: Any?): Any? = when {
        v == null || v == JSONObject.NULL -> null
        v is JSONObject -> v.keys().asSequence().associateWith { fromJson(v.get(it)) }
        v is JSONArray -> (0 until v.length()).map { fromJson(v.get(it)) }
        else -> v
    }
}
