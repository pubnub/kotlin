package com.pubnub.kmp

import cocoapods.PubNubSwift.KMPAnyJSON
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSNull
import platform.Foundation.NSNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class DataSyncAppleJsonTest {
    @Test
    fun cfBooleanReadsAsBoolean() {
        assertEquals(true, fromAppleJson(cfBoolean(true)))
        assertEquals(false, fromAppleJson(cfBoolean(false)))
    }

    @Test
    fun signedIntegersReadAsLong() {
        assertEquals(-1L, fromAppleJson(NSNumber(longLong = -1L)))
        assertEquals(Long.MIN_VALUE, fromAppleJson(NSNumber(longLong = Long.MIN_VALUE)))
        assertEquals(1L, fromAppleJson(NSNumber(int = 1)))
    }

    @Test
    fun unsignedUpToLongMaxReadsAsLong() {
        assertEquals(Long.MAX_VALUE, fromAppleJson(NSNumber(unsignedLongLong = Long.MAX_VALUE.toULong())))
        assertEquals(0L, fromAppleJson(NSNumber(unsignedLongLong = 0uL)))
    }

    @Test
    fun unsignedAboveLongMaxReadsAsPositiveDouble() {
        val value = assertIs<Double>(fromAppleJson(NSNumber(unsignedLongLong = Long.MAX_VALUE.toULong() + 1uL)))
        assertTrue(value > 0, "never a wrapped negative: $value")
        val max = assertIs<Double>(fromAppleJson(NSNumber(unsignedLongLong = ULong.MAX_VALUE)))
        assertTrue(max > 1.8e19, "$max")
    }

    @Test
    fun floatingPointAndDecimalReadAsDouble() {
        assertEquals(1.5, fromAppleJson(NSNumber(double = 1.5)))
        assertEquals(2.25, fromAppleJson(NSDecimalNumber(string = "2.25")))
    }

    @Test
    fun containersAreConverted() {
        val result = fromAppleJson(mapOf("a" to listOf(NSNumber(longLong = 3L), NSNull.`null`()), "b" to "s"))
        assertEquals(mapOf("a" to listOf(3L, null), "b" to "s"), result)
        assertIs<LinkedHashMap<*, *>>(result)
    }

    @Test
    fun jsonNullThroughKMPAnyJSONReadsAsKotlinNull() {
        // "b" is 2, not 0/1: PubNubSwift 11.2.0 turns a 0/1 NSNumber into a boolean (AppleJsonNumberFidelity).
        val result = assertIs<Map<*, *>>(fromAppleJson(KMPAnyJSON(mapOf("a" to NSNull.`null`(), "b" to 2L)).asMap()))
        assertTrue(result.containsKey("a"))
        assertNull(result["a"])
        assertEquals(2L, result["b"])
    }

    @Test
    fun appleJsonObjectReadsAMap() {
        assertEquals(mapOf("x" to "y"), appleJsonObject(KMPAnyJSON(mapOf("x" to "y"))))
        assertNull(appleJsonObject(null))
    }
}
