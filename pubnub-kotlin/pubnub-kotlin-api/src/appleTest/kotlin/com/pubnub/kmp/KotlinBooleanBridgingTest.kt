package com.pubnub.kmp

import cocoapods.PubNubSwift.KMPAnyJSON
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSMutableArray
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Guards the non-DataSync Kotlin → Swift hand-off (`message`, `meta`, `state`, `custom`), which passes Kotlin values to
 * PubNubSwift as they are.
 *
 * From PubNubSwift 11.2.1 an NSNumber is a JSON boolean only when it is the kCFBooleanTrue/False singleton, so a Kotlin
 * `Boolean` stays a JSON boolean only because Kotlin/Native bridges it to that singleton. That is a runtime detail, not
 * a contract: if a Kotlin upgrade changes it, these tests fail instead of `true` silently going out as `1`.
 */
@OptIn(ExperimentalForeignApi::class)
class KotlinBooleanBridgingTest {
    /** A Kotlin Boolean passed as an ObjC `id` (e.g. `publish(message = true)`) is the CFBoolean singleton. */
    @Test
    fun booleanPassedAsIdIsCFBooleanSingleton() {
        val bridged = NSMutableArray().apply {
            addObject(true)
            addObject(false)
        }
        assertSame(cfBoolean(true), bridged.objectAtIndex(0u))
        assertSame(cfBoolean(false), bridged.objectAtIndex(1u))
    }

    /** Swift reads Kotlin booleans inside maps and lists as JSON booleans, and 0 / 1 as numbers. */
    @Test
    fun booleansInsideKotlinCollectionsStayJsonBooleansInSwift() {
        val value = mapOf(
            "t" to true,
            "f" to false,
            "one" to 1,
            "zero" to 0L,
            "nested" to mapOf("b" to true),
            "list" to listOf(false, 1),
        )
        assertEquals(
            mapOf(
                "t" to true,
                "f" to false,
                "one" to 1L,
                "zero" to 0L,
                "nested" to mapOf("b" to true),
                "list" to listOf(false, 1L),
            ),
            fromAppleJson(KMPAnyJSON(value).asMap())
        )
    }
}
