package com.pubnub.kmp

import cocoapods.PubNubSwift.KMPAnyJSON
import cocoapods.PubNubSwift.KMPDataSyncAddOperation
import cocoapods.PubNubSwift.KMPDataSyncCopyOperation
import cocoapods.PubNubSwift.KMPDataSyncMoveOperation
import cocoapods.PubNubSwift.KMPDataSyncRemoveOperation
import cocoapods.PubNubSwift.KMPDataSyncReplaceOperation
import cocoapods.PubNubSwift.KMPDataSyncTestOperation
import cocoapods.PubNubSwift.KMPLogLevel
import cocoapods.PubNubSwift.KMPPubNub
import com.pubnub.api.PubNubException
import com.pubnub.api.datasync.DataSyncImpl
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import com.pubnub.api.v2.callbacks.Result
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.Foundation.NSMutableArray
import platform.Foundation.NSMutableDictionary
import platform.Foundation.NSNull
import platform.Foundation.NSNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class DataSyncAppleWriteBridgingTest {
    private fun bridge(value: Any?, coercesZeroOne: Boolean = false) =
        toAppleJson("createEntity", value, "payload", coercesZeroOne)

    /** Regression: a Kotlin Boolean in a payload must reach Swift as a JSON boolean, numbers as numbers. */
    @Test
    fun kotlinBooleanAndNumbersSurviveTheSwiftRoundTrip() {
        val bridged = bridge(mapOf("flag" to true, "off" to false, "n" to 5L, "d" to 2.5, "list" to listOf(true, null)))
        val echoed = fromAppleJson(KMPAnyJSON(bridged).asMap())

        assertEquals(
            mapOf("flag" to true, "off" to false, "n" to 5L, "d" to 2.5, "list" to listOf(true, null)),
            echoed
        )
    }

    @Test
    fun booleansBecomeCFBooleanSingletons() {
        val dictionary = assertIs<NSMutableDictionary>(bridge(mapOf("t" to true, "f" to false)))
        assertSame(cfBoolean(true), dictionary.objectForKey("t"))
        assertSame(cfBoolean(false), dictionary.objectForKey("f"))
    }

    /**
     * Probe, not a contract: what K/N hands to ObjC for a boxed Kotlin Boolean. Observed with Kotlin/Native here: the
     * CFBoolean singleton (K/N bridges `Boolean` via `+[NSNumber numberWithBool:]`), both as a direct `id` argument and
     * inside a Kotlin `Map` read by Swift. The explicit [cfBoolean] conversion stays as a guarantee that does not
     * depend on that runtime detail.
     */
    @Test
    fun kotlinBooleanBridgingIsReported() {
        val direct = NSMutableArray().apply { addObject(true) }.objectAtIndex(0u)
        val viaMap = KMPAnyJSON(mapOf("b" to true)).asMap()?.get("b")
        println(
            "K/N Boolean → ObjC: direct isCFBoolean=${(direct as? NSNumber)?.let(::isCFBoolean)}, " +
                "via Kotlin Map + KMPAnyJSON isCFBoolean=${(viaMap as? NSNumber)?.let(::isCFBoolean)}"
        )
        assertTrue(isCFBoolean(cfBoolean(true)))
        assertFalse(isCFBoolean(NSNumber(longLong = 1L)))
    }

    @Test
    fun numbersGetIntegerAndDoubleObjCTypes() {
        val dictionary = assertIs<NSMutableDictionary>(bridge(mapOf("i" to 7, "l" to 8L, "d" to 1.5)))
        assertEquals("q", (dictionary.objectForKey("i") as NSNumber).objCType?.toKString())
        assertEquals("q", (dictionary.objectForKey("l") as NSNumber).objCType?.toKString())
        assertEquals("d", (dictionary.objectForKey("d") as NSNumber).objCType?.toKString())
    }

    @Test
    fun nullListElementBecomesNSNull() {
        val array = assertIs<NSMutableArray>(bridge(listOf(1L, null)))
        assertIs<NSNull>(array.objectAtIndex(1u))
    }

    @Test
    fun guardOnRejectsZeroAndOneWithPath() {
        val one = assertFailsWith<IllegalArgumentException> { bridge(mapOf("a" to mapOf("b" to 1)), coercesZeroOne = true) }
        assertTrue(one.message.orEmpty().contains("payload/a/b"), one.message)
        assertTrue(one.message.orEmpty().contains("JSON true"), one.message)
        assertTrue(one.message.orEmpty().startsWith("DataSync createEntity: "), one.message)

        val zero = assertFailsWith<IllegalArgumentException> { bridge(listOf(0.0), coercesZeroOne = true) }
        assertTrue(zero.message.orEmpty().contains("payload[0]"), zero.message)
        assertTrue(zero.message.orEmpty().contains("JSON false"), zero.message)
    }

    @Test
    fun guardOnKeepsBooleansAndOtherNumbers() {
        val dictionary = assertIs<NSMutableDictionary>(bridge(mapOf("b" to true, "n" to 2L, "d" to 0.5), coercesZeroOne = true))
        assertSame(cfBoolean(true), dictionary.objectForKey("b"))
        assertEquals(2L, (dictionary.objectForKey("n") as NSNumber).longLongValue)
    }

    @Test
    fun guardOffSendsZeroAndOneAsNumbers() {
        val dictionary = assertIs<NSMutableDictionary>(bridge(mapOf("one" to 1, "zero" to 0.0), coercesZeroOne = false))
        val one = dictionary.objectForKey("one") as NSNumber
        assertFalse(isCFBoolean(one))
        assertEquals("q", one.objCType?.toKString())
        assertEquals("d", (dictionary.objectForKey("zero") as NSNumber).objCType?.toKString())
    }

    @Test
    fun patchOpsMapToTypedSwiftOperationsInOrder() {
        val ops = appleDataSyncPatchOps(
            "updateEntity",
            listOf(
                PNJsonPatchOperation("add", "/a", "x"),
                PNJsonPatchOperation("remove", "/b"),
                PNJsonPatchOperation("replace", "/c", true),
                PNJsonPatchOperation("move", "/d", from = "/e"),
                PNJsonPatchOperation("copy", "/f", from = "/g"),
                PNJsonPatchOperation("test", "/h", "y"),
            )
        )
        assertEquals("x", assertIs<KMPDataSyncAddOperation>(ops[0]).value())
        assertEquals("/b", assertIs<KMPDataSyncRemoveOperation>(ops[1]).path())
        assertSame(cfBoolean(true), assertIs<KMPDataSyncReplaceOperation>(ops[2]).value())
        assertEquals("/e", assertIs<KMPDataSyncMoveOperation>(ops[3]).from())
        assertEquals("/g", assertIs<KMPDataSyncCopyOperation>(ops[4]).from())
        assertEquals("y", assertIs<KMPDataSyncTestOperation>(ops[5]).value())
    }

    @Test
    fun nullPatchValueBridgesAsSwiftNil() {
        val ops = appleDataSyncPatchOps("updateEntity", listOf(PNJsonPatchOperation("add", "/a", null)))
        assertNull(assertIs<KMPDataSyncAddOperation>(ops.single()).value())
    }

    private fun dataSync() = DataSyncImpl(KMPPubNub(user = "u", subKey = "demo", pubKey = "demo", logLevel = KMPLogLevel(0u)))

    private fun <T> PNFuture<T>.failureNow(): Throwable {
        var result: Result<T>? = null
        async { result = it }
        return assertIs<Throwable>(result?.exceptionOrNull(), "expected a synchronous pre-I/O failure")
    }

    @Test
    fun unknownOpIsAPreIoFailureWithStatusZero() {
        val e = assertIs<PubNubException>(
            dataSync().updateEntity("id", listOf(PNJsonPatchOperation("bogus", "/a"))).failureNow()
        )
        assertEquals(0, e.statusCode)
        assertIs<IllegalArgumentException>(e.cause)
        assertEquals("DataSync updateEntity: unknown op 'bogus'", e.message)
    }

    @Test
    fun unsupportedPayloadIsAPreIoFailure() {
        val e = assertIs<PubNubException>(dataSync().createEntity("C", 1, payload = mapOf("u" to 3u)).failureNow())
        assertEquals(0, e.statusCode)
        assertTrue(e.message.orEmpty().contains("payload/u"), e.message)
    }

    @Test
    fun blankIdIsAPreIoFailure() {
        val e = assertIs<PubNubException>(dataSync().getUser(" ").failureNow())
        assertEquals(0, e.statusCode)
    }
}
