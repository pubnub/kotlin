package com.pubnub.kmp

import cocoapods.PubNubSwift.KMPAnyJSON
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class AppleBridgeBooleansTest {
    @Test
    fun topLevelBooleanBecomesCFBoolean() {
        assertSame(cfBoolean(true), appleBridgeBooleans(true))
        assertSame(cfBoolean(false), appleBridgeBooleans(false))
    }

    @Test
    fun nestedBooleansAreReplacedAndNullsKept() {
        val bridged = assertIs<Map<*, *>>(
            appleBridgeBooleans(mapOf("a" to mapOf("b" to true), "list" to listOf(false, null, 1), "n" to null))
        )
        assertSame(cfBoolean(true), (bridged["a"] as Map<*, *>)["b"])
        val list = bridged["list"] as List<*>
        assertSame(cfBoolean(false), list[0])
        assertNull(list[1])
        assertEquals(1, list[2])
        assertTrue(bridged.containsKey("n"))
        assertNull(bridged["n"])
    }

    @Test
    fun otherValuesAreReturnedAsTheSameInstance() {
        val array = arrayOf(true)
        val text = "s"
        assertSame(array, appleBridgeBooleans(array))
        assertSame(text, appleBridgeBooleans(text))
        assertNull(appleBridgeBooleans(null))
    }

    @Test
    fun customObjectIsWalkedLikeAMap() {
        val bridged = assertIs<Map<*, *>>(appleBridgeBooleans(CustomObject(mapOf("b" to true))))
        assertSame(cfBoolean(true), bridged["b"])
    }

    @Test
    fun publishArgsBridgeMessageAndMeta() {
        val args = publishArgs(mapOf("m" to true), mapOf("x" to false))
        assertSame(cfBoolean(true), (args.message as Map<*, *>)["m"])
        assertSame(cfBoolean(false), (args.meta as Map<*, *>)["x"])
        assertSame(cfBoolean(true), messageArg(true))
    }

    /** Regression: a Kotlin Boolean in `custom` / `state` reaches Swift's JSON as a boolean. */
    @Test
    fun customAndStateArgsKeepBooleansThroughSwift() {
        val custom = customArg(mapOf("b" to true)).asMap()?.get("b")
        val state = stateArg(mapOf("b" to false)).asMap()?.get("b")
        assertTrue(isCFBoolean(assertIs<NSNumber>(custom)))
        assertTrue(isCFBoolean(assertIs<NSNumber>(state)))
        assertEquals(true, fromAppleJson(custom))
        assertEquals(false, fromAppleJson(state))
        assertEquals(mapOf("k" to "v"), fromAppleJson(KMPAnyJSON(appleBridgeBooleans(mapOf("k" to "v"))).asMap()))
    }
}
