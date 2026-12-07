package com.pubnub.api.datasync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataSyncJsonValuesTest {
    private enum class Color { RED }

    private data class Address(val city: String)

    private fun normalize(value: Any?, path: String = "payload") = DataSyncJsonValues.normalize("createEntity", value, "T", path)

    @Test
    fun scalarsPassThrough() {
        assertNull(normalize(null))
        assertEquals("s", normalize("s"))
        assertEquals(true, normalize(true))
        assertEquals(5, normalize(5))
        assertEquals(5L, normalize(5L))
        assertEquals(1.5, normalize(1.5))
    }

    @Test
    fun enumAndCharBecomeStrings() {
        assertEquals("RED", normalize(Color.RED))
        assertEquals("c", normalize('c'))
    }

    @Test
    fun arraysAndCollectionsBecomeLists() {
        assertEquals(listOf<Any?>(1.toByte(), 2.toByte()), normalize(byteArrayOf(1, 2)))
        assertEquals(listOf<Any?>(1), normalize(intArrayOf(1)))
        assertEquals(listOf<Any?>(1L, 2L), normalize(longArrayOf(1L, 2L)))
        assertEquals(listOf<Any?>(true), normalize(booleanArrayOf(true)))
        assertEquals(listOf<Any?>("a", "b"), normalize(charArrayOf('a', 'b')))
        assertEquals(listOf<Any?>("a", null), normalize(arrayOf("a", null)))
        assertEquals(listOf<Any?>("x"), normalize(setOf("x")))
        assertIs<ArrayList<*>>(normalize(listOf(1)))
    }

    @Test
    fun nullMapValuesAreOmittedAndNullListElementsKept() {
        val result = normalize(mapOf("a" to mapOf("b" to null, "c" to 1), "list" to listOf(1, null))) as Map<*, *>
        val nested = result["a"] as Map<*, *>
        assertFalse(nested.containsKey("b"))
        assertEquals(1, nested["c"])
        assertEquals(listOf<Any?>(1, null), result["list"])
        assertIs<LinkedHashMap<*, *>>(result)
    }

    @Test
    fun mapKeysAreStringified() {
        val result = normalize(mapOf(1 to "one")) as Map<*, *>
        assertEquals("one", result["1"])
    }

    @Test
    fun unsupportedTypesAreRejectedWithPath() {
        val inputs = listOf<Any>(Address("X"), 3u, Double.NaN, Float.POSITIVE_INFINITY, Pair(1, 2))
        for (input in inputs) {
            val e = assertFailsWith<IllegalArgumentException>("input $input") {
                normalize(mapOf("x" to mapOf("y" to input)))
            }
            val message = e.message.orEmpty()
            assertTrue(message.startsWith("DataSync createEntity: "), message)
            assertTrue(message.contains("payload/x/y"), message)
            assertTrue(message.contains("on the T target"), message)
        }
    }

    @Test
    fun listPathUsesIndex() {
        val e = assertFailsWith<IllegalArgumentException> { normalize(listOf<Any>(1, 3u), path = "value") }
        assertTrue(e.message.orEmpty().contains("value[1]"), e.message)
    }

    @Test
    fun nullMapKeyIsRejected() {
        // Documented divergence: Gson writes the key "null"; non-JVM fails closed.
        val e = assertFailsWith<IllegalArgumentException> { normalize(mapOf(null to 1)) }
        assertTrue(e.message.orEmpty().contains("null map key"), e.message)
    }
}
