package com.pubnub.kmp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataSyncJsValuesTest {
    @Test
    fun safeLongBecomesJsNumber() {
        val value: dynamic = dataSyncJsValue("createEntity", 5L, "payload")
        assertEquals("number", jsTypeOf(value))
        assertEquals(5, value)
    }

    @Test
    fun longOutsideSafeRangeIsRejected() {
        for (input in listOf(Long.MAX_VALUE, Long.MIN_VALUE, 9_007_199_254_740_992L)) {
            val e = assertFailsWith<IllegalArgumentException> { dataSyncJsValue("createEntity", input, "payload") }
            assertTrue(e.message.orEmpty().startsWith("DataSync createEntity: integer $input at payload"), e.message)
        }
        // the boundary itself is representable
        assertEquals("number", jsTypeOf(dataSyncJsValue("createEntity", 9_007_199_254_740_991L, "payload")))
    }

    @Test
    fun nestedLongInListAndLongArrayBecomeNumbers() {
        val value: dynamic = dataSyncJsValue("createEntity", mapOf("list" to listOf(1L, 2L), "arr" to longArrayOf(3L)), "payload")
        assertTrue(js("Array.isArray")(value.list) as Boolean)
        assertEquals("number", jsTypeOf(value.list[0]))
        assertEquals(2, value.list[1])
        assertTrue(js("Array.isArray")(value.arr) as Boolean)
        assertEquals(3, value.arr[0])
    }

    @Test
    fun nestedLongOutOfRangeIsRejectedWithPath() {
        val e = assertFailsWith<IllegalArgumentException> {
            dataSyncJsValue("setUser", mapOf("a" to listOf(1, Long.MAX_VALUE)), "payload")
        }
        assertTrue(e.message.orEmpty().contains("payload/a[1]"), e.message)
    }

    @Test
    fun protoKeyIsAnOwnPropertyAndSerialized() {
        val value: dynamic = dataSyncJsValue("createEntity", mapOf("__proto__" to "x"), "payload")
        assertTrue(js("Object.prototype.hasOwnProperty").call(value, "__proto__") as Boolean)
        assertTrue((js("JSON.stringify")(value) as String).contains("\"__proto__\":\"x\""))
    }

    @Test
    fun fromDataSyncJsConvertsNestedArraysAndObjects() {
        val result = fromDataSyncJs("getEntity", js("JSON.parse('{\"a\":[1,{\"b\":true}],\"c\":{\"d\":null},\"e\":\"s\"}')"))
        val map = assertIs<Map<*, *>>(result)
        val list = assertIs<List<*>>(map["a"])
        assertEquals(1, list[0])
        assertEquals(true, assertIs<Map<*, *>>(list[1])["b"])
        val c = assertIs<Map<*, *>>(map["c"])
        assertTrue(c.containsKey("d"))
        assertNull(c["d"])
        assertEquals("s", map["e"])
        assertNull(fromDataSyncJs("getEntity", null))
        assertNull(fromDataSyncJs("getEntity", undefined))
    }

    @Test
    fun fromDataSyncJsKeepsOwnProtoKey() {
        val result = assertIs<Map<*, *>>(fromDataSyncJs("getEntity", js("JSON.parse('{\"__proto__\":1}')")))
        assertEquals(1, result["__proto__"])
    }

    @Test
    fun unsafeIntegerIsPassedThroughAndWarnedOnce() {
        var result: Any? = null
        val warnings = captureWarnings {
            result = fromDataSyncJs("getEntity", js("JSON.parse('{\"n\":12345678901234567890,\"m\":[98765432109876543210]}')"))
        }
        val map = assertIs<Map<*, *>>(result)
        assertEquals(12345678901234567890.0, (map["n"] as Number).toDouble())
        assertEquals(1, warnings.size, warnings.toString())
        assertTrue(warnings[0].startsWith("DataSync getEntity: payload number at payload/n exceeds"), warnings[0])
    }

    @Test
    fun queryValueWrapsOnlyEmptyStrings() {
        val empty: dynamic = queryValue("")
        assertTrue(js("Array.isArray")(empty) as Boolean)
        assertEquals(1, empty.length)
        assertEquals("", empty[0])
        assertEquals("abc", queryValue("abc"))
    }
}
