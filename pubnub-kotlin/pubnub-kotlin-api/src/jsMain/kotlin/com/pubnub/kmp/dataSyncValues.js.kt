package com.pubnub.kmp

import com.pubnub.api.datasync.DataSyncJsonValues

/** Largest integer a JS number holds exactly (2^53 - 1), `Number.MAX_SAFE_INTEGER`. */
private const val MAX_SAFE_INTEGER: Long = 9_007_199_254_740_991L

/**
 * A DataSync `payload` / patch `value` as handed to npm: [DataSyncJsonValues.normalize] (shared write rules), then
 * [toDataSyncJs].
 *
 * @throws IllegalArgumentException if the value has no JSON encoding matching JVM (callers turn it into a failed
 *   future before any I/O).
 */
internal fun dataSyncJsValue(op: String, value: Any?, path: String): dynamic =
    toDataSyncJs(op, DataSyncJsonValues.normalize(op, value, "JS", path), path)

/**
 * Kotlin -> JS for an already normalized DataSync value (DataSync only; `adjustCollectionTypes` is not used because it
 * turns `Long` into a string).
 *
 * - W1: `Long` within ±(2^53 - 1) -> JS number; outside -> [IllegalArgumentException] (it can't be sent unchanged).
 * - W3: maps -> objects created with `Object.create(null)`, so a `"__proto__"` key is an own property.
 * - W4: lists -> JS arrays; null elements -> JSON `null`.
 */
internal fun toDataSyncJs(op: String, normalized: Any?, path: String): dynamic =
    when (normalized) {
        null -> null
        is Long -> {
            if (normalized > MAX_SAFE_INTEGER || normalized < -MAX_SAFE_INTEGER) {
                throw IllegalArgumentException(
                    "DataSync $op: integer $normalized at $path is outside the JS safe integer range " +
                        "(±9007199254740991) and can't be sent unchanged on the JS target"
                )
            }
            normalized.toDouble()
        }
        is String, is Boolean, is Number -> normalized
        is Map<*, *> -> {
            val obj: dynamic = js("Object.create(null)")
            for ((key, item) in normalized) {
                val name = key.toString()
                obj[name] = toDataSyncJs(op, item, "$path/$name")
            }
            obj
        }
        is List<*> -> {
            val array: dynamic = js("[]")
            normalized.forEachIndexed { index, item -> array.push(toDataSyncJs(op, item, "$path[$index]")) }
            array
        }
        // Unreachable: DataSyncJsonValues.normalize only returns the types above.
        else -> error("DataSync $op: unexpected normalized value of type ${normalized::class.simpleName} at $path")
    }

/**
 * JS -> Kotlin for DataSync REST results and realtime payloads:
 * - R1: `null` / `undefined` -> `null`;
 * - R2: arrays -> `ArrayList`, recursively;
 * - R3: plain objects -> `LinkedHashMap` over `Object.keys` (an own `"__proto__"` key included), recursively;
 * - R4: numbers, strings, booleans -> as is;
 * - R5: an integral number outside the JS safe integer range is passed through (npm's `JSON.parse` already rounded
 *   it) and a warning is logged once per conversion.
 */
internal fun fromDataSyncJs(op: String, value: dynamic): Any? = DataSyncJsReader(op).read(value, "payload")

private class DataSyncJsReader(private val op: String) {
    private var warned = false

    fun read(value: dynamic, path: String): Any? =
        when {
            value == null -> null
            js("Array.isArray")(value) as Boolean -> readArray(value, path)
            jsTypeOf(value) == "object" -> readObject(value, path)
            jsTypeOf(value) == "number" -> readNumber(value, path)
            else -> value.unsafeCast<Any>()
        }

    private fun readArray(value: dynamic, path: String): ArrayList<Any?> {
        val length = value.length as Int
        val result = ArrayList<Any?>(length)
        for (i in 0 until length) {
            result.add(read(value[i], "$path[$i]"))
        }
        return result
    }

    private fun readObject(value: dynamic, path: String): LinkedHashMap<String, Any?> {
        val keys = js("Object.keys")(value).unsafeCast<Array<String>>()
        val result = LinkedHashMap<String, Any?>()
        for (key in keys) {
            result[key] = read(value[key], "$path/$key")
        }
        return result
    }

    private fun readNumber(value: dynamic, path: String): Any {
        val isInteger = js("Number.isInteger")(value) as Boolean
        val isSafe = js("Number.isSafeInteger")(value) as Boolean
        if (isInteger && !isSafe && !warned) {
            warned = true
            console.warn("DataSync $op: payload number at $path exceeds the JS safe integer range; value may be imprecise")
        }
        return value.unsafeCast<Any>()
    }
}

/**
 * D11: npm 14.1.0 drops `filter`, `filterFast` and `cursor` when they are falsy, while JVM and Swift send `""`. An
 * empty value is passed as the one-element array `[""]`, which is truthy (so npm keeps it) and which npm's query
 * encoder renders as `key=` (`queryStringFromObject`, and request signing uses the same rule). JS then sends the same
 * query as JVM.
 */
internal fun queryValue(value: String): dynamic =
    if (value.isEmpty()) {
        arrayOf("")
    } else {
        value
    }
