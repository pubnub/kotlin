package com.pubnub.api.datasync

/**
 * The write rules for DataSync `payload` values and `PNJsonPatchOperation.value` on the non-JVM targets (JS, Apple).
 *
 * JVM serializes these values with Gson (`pubnub-kotlin-impl` `MapperManager`, no `serializeNulls`). This object maps a
 * Kotlin value onto the same JSON, or rejects it before I/O when no matching JSON exists. Keep it in sync with the Gson
 * behavior it mirrors:
 *
 * - `null`, `String`, `Boolean`, `Int`/`Long`/`Short`/`Byte`, finite `Double`/`Float`: unchanged.
 * - `Char` → `String`; `Enum` → its `name`.
 * - primitive arrays, `Array`, `Collection` (incl. `Set`) → `ArrayList`, null elements kept.
 * - `Map` → `LinkedHashMap<String, Any?>` with `toString()` keys; null values omitted (as Gson does).
 *
 * Rejected with [IllegalArgumentException]: NaN / ±Infinity (Gson throws by default), a `null` map key (Gson would
 * write the key `"null"`; a documented divergence, non-JVM fails closed), and every other type (data classes, unsigned
 * types, `Pair`, ...), which Gson would serialize reflectively.
 */
internal object DataSyncJsonValues {
    /**
     * Returns [value] as a tree made only of `null`, `String`, `Boolean`, `Int`/`Long`/`Short`/`Byte`,
     * `Double`/`Float`, `LinkedHashMap<String, Any?>` and `ArrayList<Any?>`.
     *
     * @param op the DataSync operation name, used in the error message (e.g. `createEntity`).
     * @param target the platform name used in the error message (`"JS"`, `"Apple"`).
     * @param path where [value] sits, used in the error message (e.g. `payload/address/tags[2]`).
     * @throws IllegalArgumentException if [value] or anything inside it has no JSON encoding that matches JVM.
     */
    fun normalize(op: String, value: Any?, target: String, path: String = "payload"): Any? =
        when (value) {
            null, is String, is Boolean -> value
            is Double -> value.also { require(it.isFinite()) { nonFiniteMessage(op, it, target, path) } }
            is Float -> value.also { require(it.isFinite()) { nonFiniteMessage(op, it, target, path) } }
            is Int, is Long, is Short, is Byte -> value
            is Char -> value.toString()
            is Enum<*> -> value.name
            is Map<*, *> -> normalizeMap(op, value, target, path)
            is Collection<*> -> normalizeList(op, value, target, path)
            else -> {
                val list = requireNotNull(arrayAsList(value)) {
                    "DataSync $op: payload value of type ${value::class.simpleName} at $path is not JSON-compatible " +
                        "on the $target target"
                }
                normalizeList(op, list, target, path)
            }
        }

    /** An object array or a primitive array as a [List]; `null` for anything else. */
    private fun arrayAsList(value: Any): List<*>? =
        when (value) {
            is Array<*> -> value.asList()
            is ByteArray -> value.asList()
            is ShortArray -> value.asList()
            is IntArray -> value.asList()
            is LongArray -> value.asList()
            is FloatArray -> value.asList()
            is DoubleArray -> value.asList()
            is BooleanArray -> value.asList()
            is CharArray -> value.asList()
            else -> null
        }

    private fun normalizeMap(op: String, map: Map<*, *>, target: String, path: String): LinkedHashMap<String, Any?> {
        val result = LinkedHashMap<String, Any?>()
        for ((key, item) in map) {
            requireNotNull(key) { "DataSync $op: null map key at $path is not JSON-compatible on the $target target" }
            if (item == null) {
                continue // Gson omits null map values (no serializeNulls)
            }
            val name = key.toString()
            result[name] = normalize(op, item, target, "$path/$name")
        }
        return result
    }

    private fun normalizeList(op: String, list: Collection<*>, target: String, path: String): ArrayList<Any?> {
        val result = ArrayList<Any?>(list.size)
        list.forEachIndexed { index, item -> result.add(normalize(op, item, target, "$path[$index]")) }
        return result
    }

    private fun nonFiniteMessage(op: String, value: Any, target: String, path: String) =
        "DataSync $op: non-finite number $value at $path is not JSON-compatible on the $target target"
}
