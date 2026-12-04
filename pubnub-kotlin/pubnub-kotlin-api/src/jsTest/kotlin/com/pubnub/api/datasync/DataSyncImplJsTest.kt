package com.pubnub.api.datasync

import com.pubnub.api.PubNub
import com.pubnub.api.PubNubError
import com.pubnub.api.PubNubException
import com.pubnub.api.UserId
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncEventResult
import com.pubnub.api.models.consumer.pubsub.datasync.PNSetDataSyncUserEventMessage
import com.pubnub.api.v2.callbacks.EventEmitter
import com.pubnub.api.v2.callbacks.Result
import com.pubnub.api.v2.createPNConfiguration
import com.pubnub.internal.v2.subscriptions.SubscriptionImpl
import com.pubnub.internal.v2.subscriptions.SubscriptionSetImpl
import com.pubnub.kmp.PNFuture
import com.pubnub.kmp.createPubNub
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.resume
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DataSyncImplJsTest {
    private lateinit var pubnub: PubNub

    @BeforeTest
    fun before() {
        pubnub = createPubNub(createPNConfiguration(UserId("datasync-js-test"), "demo", "demo", authToken = null))
    }

    @AfterTest
    fun after() {
        pubnub.destroy()
    }

    /** The synchronous result of a future that fails before any I/O. */
    private fun <T> PNFuture<T>.immediate(): Result<T> {
        var result: Result<T>? = null
        async { result = it }
        return assertIs<Result<T>>(result, "expected an immediate (pre-I/O) result")
    }

    private suspend fun <T> PNFuture<T>.awaitResult(): Result<T> =
        suspendCancellableCoroutine { cont -> async { cont.resume(it) } }

    private fun assertPreIoFailure(result: Result<*>, message: String) {
        val e = assertIs<PubNubException>(result.exceptionOrNull())
        assertEquals(0, e.statusCode)
        assertEquals(message, e.message)
        assertIs<IllegalArgumentException>(e.cause)
    }

    /** The rules are in `DataSyncPlatformSupportTest`; this checks that each kind of check is wired into the ops. */
    @Test
    fun localChecksFailBeforeIo() {
        assertPreIoFailure(pubnub.dataSync.getEntity(" ").immediate(), PubNubError.ENTITY_ID_MISSING.message)
        assertPreIoFailure(
            pubnub.dataSync.updateRelationship("r-1", emptyList()).immediate(),
            PubNubError.JSON_PATCH_OPERATIONS_MISSING.message
        )
        assertPreIoFailure(
            pubnub.dataSync.getUsers(sort = listOf(PNDataSyncSortField(""))).immediate(),
            "DataSync sort property must not be blank."
        )
    }

    @Test
    fun unrepresentablePayloadFailsBeforeIo() {
        val result = pubnub.dataSync.createEntity("TestNode", 1, payload = mapOf("big" to Long.MAX_VALUE)).immediate()
        val e = assertIs<PubNubException>(result.exceptionOrNull())
        assertEquals(0, e.statusCode)
        assertIs<IllegalArgumentException>(e.cause)
        assertTrue(e.message.orEmpty().startsWith("DataSync createEntity: integer"), e.message)

        val typed = pubnub.dataSync.setEntity("e-1", 1, payload = mapOf("x" to Pair(1, 2))).immediate()
        assertTrue(typed.exceptionOrNull()?.message.orEmpty().contains("not JSON-compatible on the JS target"))
    }

    @Test
    fun unknownPatchOpIsRejectedByNpmValidation() = runTest {
        val result = pubnub.dataSync.updateEntity("e-1", listOf(PNJsonPatchOperation("foo", "/payload/a", 1))).awaitResult()
        val e = assertIs<PubNubException>(result.exceptionOrNull())
        val message = e.message.orEmpty()
        assertFalse(message.startsWith("DataSync "), message)
        // npm's validation error: a generic message, the validateJsonPatchInput text in the npm error's `status`
        assertEquals("Validation failed, check status for details", message)
        val status = js("JSON.stringify")(e.cause.asDynamic().status) as String
        assertTrue(status.contains("op must be one of"), status)
    }

    @Test
    fun handlesAreEqualByTypePubnubAndId() {
        assertEquals(pubnub.dataSyncUser("u-1"), pubnub.dataSyncUser("u-1"))
        assertEquals(pubnub.dataSyncUser("u-1").hashCode(), pubnub.dataSyncUser("u-1").hashCode())
        assertNotEquals<Any>(pubnub.dataSyncUser("u-1"), pubnub.dataSyncChannel("u-1"))
        assertNotEquals(pubnub.dataSyncEntity("e-1"), pubnub.dataSyncEntity("e-2"))
        assertEquals("u-1", pubnub.dataSyncUser("u-1").id)
    }

    @Test
    fun subscriptionOnDataSyncDeliversConvertedEventsAndClears() {
        val jsSubscription: dynamic = js("({})")
        assertOnDataSyncWiring(SubscriptionImpl(jsSubscription), jsSubscription)
    }

    @Test
    fun subscriptionSetOnDataSyncDeliversConvertedEventsAndClears() {
        val jsSubscriptionSet: dynamic = js("({})")
        assertOnDataSyncWiring(SubscriptionSetImpl(jsSubscriptionSet), jsSubscriptionSet)
    }

    /** [emitter] sets npm's `onDataSync` on [npmTarget]: converts events, drops malformed ones, clears on `null`. */
    private fun assertOnDataSyncWiring(emitter: EventEmitter, npmTarget: dynamic) {
        val received = mutableListOf<PNDataSyncEventResult>()
        val callback: (PNDataSyncEventResult) -> Unit = { received.add(it) }

        emitter.onDataSync = callback
        assertSame(callback, emitter.onDataSync)

        val event: dynamic = js(
            "({ channel: 'u-1', subscription: 'u-1', timetoken: '17000000000000000', message: { version: '1.0'," +
                " source: 'data-sync', type: 'user', className: 'User', classLevel: 'Global', classVersion: 1," +
                " event: 'create', objectType: 'user', data: { id: 'u-1', createdAt: 'c', updatedAt: 'u', eTag: 't'," +
                " expiresAt: 'x' } } })"
        )
        npmTarget.onDataSync(event)
        assertEquals(1, received.size)
        assertIs<PNSetDataSyncUserEventMessage>(received[0].extractedMessage)

        // a malformed event is dropped, not thrown into npm's dispatcher
        npmTarget.onDataSync(js("({ message: { type: 'user', event: 'create', data: null } })"))
        assertEquals(1, received.size)

        emitter.onDataSync = null
        assertNull(emitter.onDataSync)
        assertTrue(npmTarget.onDataSync == undefined)
    }
}
