package com.pubnub.api.legacy.managers

import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching
import com.google.gson.JsonPrimitive
import com.pubnub.api.PubNub
import com.pubnub.api.callbacks.SubscribeCallback
import com.pubnub.api.crypto.CryptoModule
import com.pubnub.api.enums.PNStatusCategory
import com.pubnub.api.legacy.BaseTest
import com.pubnub.api.logging.CustomLogger
import com.pubnub.api.logging.LogMessage
import com.pubnub.api.models.consumer.PNStatus
import com.pubnub.api.models.consumer.pubsub.PNEvent
import com.pubnub.api.models.consumer.pubsub.PNMessageResult
import com.pubnub.api.models.consumer.pubsub.PNPresenceEventResult
import com.pubnub.api.models.consumer.pubsub.PNSignalResult
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncEventResult
import com.pubnub.api.models.consumer.pubsub.files.PNFileEventResult
import com.pubnub.api.models.consumer.pubsub.message_actions.PNMessageActionResult
import com.pubnub.api.models.consumer.pubsub.objects.PNObjectEventResult
import com.pubnub.api.v2.subscriptions.SubscriptionCursor
import com.pubnub.api.v2.subscriptions.SubscriptionOptions
import com.pubnub.internal.PubNubImpl
import com.pubnub.internal.crypto.encryptString
import com.pubnub.internal.workers.SubscribeMessageProcessor.Companion.TYPE_DATASYNC
import com.pubnub.internal.workers.SubscribeMessageProcessor.Companion.TYPE_FILES
import com.pubnub.internal.workers.SubscribeMessageProcessor.Companion.TYPE_MESSAGE
import com.pubnub.internal.workers.SubscribeMessageProcessor.Companion.TYPE_MESSAGE_ACTION
import com.pubnub.internal.workers.SubscribeMessageProcessor.Companion.TYPE_OBJECT
import com.pubnub.internal.workers.SubscribeMessageProcessor.Companion.TYPE_SIGNAL
import org.awaitility.Awaitility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit

/**
 * Subscribe de-duplication seen from the application: what listeners get for a given sequence of subscribe responses.
 * Every sequence ends with a [MARKER] message, so a test asserts totals only after everything before it was handled.
 */
class SubscribeDeduplicationTest : BaseTest() {
    private val listener = RecordingListener()

    //region Key and settings
    @Test
    fun `duplicate reaches a client-level listener once with default configuration`() {
        stubReceive(HANDSHAKE_TT, event("m1"), event("m1"), marker())

        subscribeAndAwaitMarker("ch1")

        assertEquals(listOf("m1", MARKER), listener.texts())
    }

    @Test
    fun `duplicate in a later response reaches a client-level listener once`() {
        stubReceive(HANDSHAKE_TT, event("m1"), next = 3)
        stubReceive(3, event("m1"), marker())

        subscribeAndAwaitMarker("ch1")

        assertEquals(listOf("m1", MARKER), listener.texts())
    }

    @Test
    fun `cache size 0 delivers duplicates and keeps the client connected`() = assertCacheSizeDisablesDeduplication(0)

    @Test
    fun `negative cache size delivers duplicates and keeps the client connected`() = assertCacheSizeDisablesDeduplication(-1)

    private fun assertCacheSizeDisablesDeduplication(cacheSize: Int) {
        config.dedupOnSubscribe = true
        config.maximumMessagesCacheSize = cacheSize
        stubReceive(HANDSHAKE_TT, event("m1"), event("m1"), marker())

        subscribeAndAwaitMarker("ch1")

        assertEquals(listOf("m1", "m1", MARKER), listener.texts())
        listener.assertNoUnexpectedDisconnect()
    }

    @Test
    fun `dedupOnSubscribe false delivers duplicates`() {
        config.dedupOnSubscribe = false
        stubReceive(HANDSHAKE_TT, event("m1"), event("m1"), marker())

        subscribeAndAwaitMarker("ch1")

        assertEquals(listOf("m1", "m1", MARKER), listener.texts())
    }

    @Test
    fun `same timetoken and payload on two channels are both delivered`() {
        config.dedupOnSubscribe = true
        stubReceive(HANDSHAKE_TT, event("m1", channel = "ch1"), event("m1", channel = "ch2"), marker())

        subscribeAndAwaitMarker("ch1", "ch2")

        assertEquals(listOf("ch1", "ch2", "ch1"), listener.messages().map { it.channel })
    }

    @Test
    fun `same timetoken, channel and payload from two publishers are both delivered`() {
        stubReceive(
            HANDSHAKE_TT,
            event("m1", publisher = "alice"),
            event("m1", publisher = "bob"),
            event("m1", publisher = "alice"),
            marker(),
        )

        subscribeAndAwaitMarker("ch1")

        assertEquals(listOf("alice", "bob", "client-1"), listener.messages().map { it.publisher })
    }

    @Test
    fun `duplicate without a publisher reaches a client-level listener once`() {
        stubReceive(HANDSHAKE_TT, event("m1", publisher = null), event("m1", publisher = null), marker())

        subscribeAndAwaitMarker("ch1")

        assertEquals(listOf("m1", MARKER), listener.texts())
    }

    @Test
    fun `different payloads with an equal Gson hash and the same timetoken are both delivered`() {
        config.dedupOnSubscribe = true
        stubReceive(HANDSHAKE_TT, rawEvent("""{"a":"a"}"""), rawEvent("""{"b":"b"}"""), marker())

        subscribeAndAwaitMarker("ch1")

        assertEquals(
            listOf("""{"a":"a"}""", """{"b":"b"}""", "\"$MARKER\""),
            listener.messages().map { it.message.toString() },
        )
    }

    @Test
    fun `duplicate of every event type reaches a client-level listener once`() {
        val events =
            listOf(
                rawEvent("\"message without type\"", timetoken = 11),
                rawEvent("\"message\"", timetoken = 12, type = TYPE_MESSAGE),
                rawEvent("\"signal\"", timetoken = 13, type = TYPE_SIGNAL),
                rawEvent(
                    """{"source":"objects","version":"2.0","event":"delete","type":"uuid","data":{"id":"u"}}""",
                    timetoken = 14,
                    type = TYPE_OBJECT,
                ),
                rawEvent(
                    """{"source":"actions","version":"1.0","event":"added","data":{"type":"reaction","value":"x","messageTimetoken":"1","actionTimetoken":"2"}}""",
                    timetoken = 15,
                    type = TYPE_MESSAGE_ACTION,
                ),
                rawEvent("""{"message":"file","file":{"id":"id","name":"name"}}""", timetoken = 16, type = TYPE_FILES),
                rawEvent(
                    """{"version":"1.0","metadata":{"event":"delete","type":"user"},"data":{"id":"u","deletedAt":"2026-03-01T00:00:00Z"}}""",
                    timetoken = 17,
                    type = TYPE_DATASYNC,
                ),
                rawEvent(
                    """{"action":"join","timestamp":1,"uuid":"u","occupancy":1}""",
                    timetoken = 18,
                    channel = "ch1-pnpres",
                    publisher = null,
                ),
            )
        stubReceive(HANDSHAKE_TT, *(events + events + marker()).toTypedArray())

        subscribeAndAwaitMarker("ch1", withPresence = true)

        assertEquals(
            listOf(
                PNMessageResult::class,
                PNMessageResult::class,
                PNSignalResult::class,
                PNObjectEventResult::class,
                PNMessageActionResult::class,
                PNFileEventResult::class,
                PNDataSyncEventResult::class,
                PNPresenceEventResult::class,
                PNMessageResult::class,
            ),
            listener.events.map { it::class },
        )
    }

    @Test
    fun `duplicate of an encrypted message is recognised`() {
        val crypto = CryptoModule.createAesCbcCryptoModule("enigma", false)
        config.cryptoModule = crypto
        val whole = JsonPrimitive(crypto.encryptString("\"secret\"")).toString()
        // decrypting a push payload changes the received object in place, so the key has to be taken before that
        val push = """{"pn_other":${JsonPrimitive(crypto.encryptString("\"secret\""))}}"""
        stubReceive(
            HANDSHAKE_TT,
            rawEvent(whole, timetoken = 11),
            rawEvent(whole, timetoken = 11),
            rawEvent(push, timetoken = 12),
            rawEvent(push, timetoken = 12),
            marker(),
        )

        subscribeAndAwaitMarker("ch1")

        assertEquals(
            listOf("\"secret\"", """{"pn_other":"secret"}""", "\"$MARKER\""),
            listener.messages().map { it.message.toString() },
        )
    }

    @Test
    fun `each PubNub instance has its own history`() {
        stubReceive(HANDSHAKE_TT, event("m1"), event("m1"), marker())
        val other = PubNubImpl(config.build())
        val otherListener = RecordingListener()
        try {
            other.addListener(otherListener)
            other.subscribe(channels = listOf("ch1"))
            otherListener.awaitText(MARKER)

            subscribeAndAwaitMarker("ch1")

            assertEquals(listOf("m1", MARKER), otherListener.texts())
            assertEquals(listOf("m1", MARKER), listener.texts())
        } finally {
            other.forceDestroy()
        }
    }
    //endregion

    //region Subscription listeners
    @Test
    fun `redelivery after subscribe without a cursor reaches subscription and set listeners once`() {
        stubReceive(HANDSHAKE_TT, event("m1"), next = 3)
        stubReceive(3, event("m1"), marker(), delayMs = 1_000)
        val subscriptionTexts = ConcurrentLinkedQueue<String>()
        val setTexts = ConcurrentLinkedQueue<String>()
        val subscription = pubnub.channel("ch1").subscription()
        val subscriptionSet = pubnub.subscriptionSetOf(setOf("ch1"))
        subscription.onMessage = { subscriptionTexts.add(it.message.asString) }
        subscriptionSet.onMessage = { setTexts.add(it.message.asString) }
        pubnub.addListener(listener)

        subscription.subscribe()
        subscriptionSet.subscribe()
        listener.awaitText("m1")
        // resets the subscriptions' own timetoken check, so only the key can recognise the repeat
        subscription.subscribe()
        subscriptionSet.subscribe()
        listener.awaitText(MARKER)

        assertEquals(listOf("m1", MARKER), subscriptionTexts.toList())
        assertEquals(listOf("m1", MARKER), setTexts.toList())
    }

    /** A subscription skips a timetoken it already accepted, so only a filter that rejects `alice` lets `bob` through. */
    @Test
    fun `same event from two publishers reaches the subscription whose filter rejects the first one`() {
        stubReceive(
            HANDSHAKE_TT,
            event("m1", publisher = "alice"),
            event("m1", publisher = "bob"),
            event("m1", publisher = "alice"),
            marker(),
        )
        val publishers = ConcurrentLinkedQueue<String>()
        val filteredPublishers = ConcurrentLinkedQueue<String>()
        val subscription = pubnub.channel("ch1").subscription()
        val filteredSubscription =
            pubnub.channel("ch1").subscription(
                SubscriptionOptions.filter { (it as? PNMessageResult)?.publisher == "bob" },
            )
        subscription.onMessage = { publishers.add(it.publisher.orEmpty()) }
        filteredSubscription.onMessage = { filteredPublishers.add(it.publisher.orEmpty()) }

        pubnub.subscriptionSetOf(setOf(subscription, filteredSubscription)).subscribe()
        Awaitility.await("marker").atMost(5, TimeUnit.SECONDS).until { "client-1" in publishers }

        assertEquals(listOf("alice", "client-1"), publishers.toList())
        assertEquals(listOf("bob"), filteredPublishers.toList())
    }

    /** Accepted trade-off: a repeat is dropped for every listener. The server was seen sending one copy only. */
    @Test
    fun `second copy sent through a group is dropped also for the group subscription`() {
        stubReceive(HANDSHAKE_TT, event("m1", match = "ch1"), event("m1", match = "grp"), marker())
        val channelTexts = ConcurrentLinkedQueue<String>()
        val groupTexts = ConcurrentLinkedQueue<String>()
        val channelSubscription = pubnub.channel("ch1").subscription()
        val groupSubscription = pubnub.channelGroup("grp").subscription()
        channelSubscription.onMessage = { channelTexts.add(it.message.asString) }
        groupSubscription.onMessage = { groupTexts.add(it.message.asString) }
        pubnub.addListener(listener)

        pubnub.subscriptionSetOf(setOf(channelSubscription, groupSubscription)).subscribe()
        listener.awaitText(MARKER)

        assertEquals(listOf("m1", MARKER), listener.texts())
        assertEquals(listOf("m1", MARKER), channelTexts.toList())
        assertEquals(emptyList<String>(), groupTexts.toList())
    }
    //endregion

    //region Replay with an app-supplied timetoken
    @Test
    fun `subscribe with an older timetoken replays events to client-level listeners only`() {
        config.dedupOnSubscribe = true
        stubReceive(HANDSHAKE_TT, event("m1", timetoken = 101), next = 102)
        stubReceive(102, next = 102)
        stubReceive(
            50,
            event("m2", timetoken = 60, channel = "ch2"),
            event("m1", timetoken = 101),
            marker(),
        )
        val ch1Texts = ConcurrentLinkedQueue<String>()
        val ch1Subscription = pubnub.channel("ch1").subscription()
        ch1Subscription.onMessage = { ch1Texts.add(it.message.asString) }
        pubnub.addListener(listener)
        ch1Subscription.subscribe()
        listener.awaitText("m1")

        pubnub.channel("ch2").subscription().subscribe(SubscriptionCursor(50))
        listener.awaitText(MARKER)

        assertEquals(listOf("m1", "m2", "m1", MARKER), listener.texts())
        assertEquals(listOf("m1", MARKER), ch1Texts.toList())
    }

    @Test
    fun `reconnect with an older timetoken replays events to client-level listeners`() {
        config.dedupOnSubscribe = true
        stubReceive(HANDSHAKE_TT, event("m1", timetoken = 101), next = 102)
        stubReceive(102, next = 102)
        stubReceive(50, event("m1", timetoken = 101), marker())
        pubnub.addListener(listener)
        pubnub.subscribe(channels = listOf("ch1"))
        listener.awaitText("m1")

        pubnub.reconnect(50)
        listener.awaitText(MARKER)

        assertEquals(listOf("m1", "m1", MARKER), listener.texts())
    }

    @Test
    fun `lower timetoken sent by the server does not replay events`() {
        stubReceive(HANDSHAKE_TT, event("m1", timetoken = 101), next = 102)
        stubReceive(102, next = 50)
        stubReceive(50, event("m1", timetoken = 101), marker())

        subscribeAndAwaitMarker("ch1")

        assertEquals(listOf("m1", MARKER), listener.texts())
    }
    //endregion

    //region Events that can't be parsed
    @Test
    fun `encrypted file event without a crypto module is skipped`() {
        val encrypted = CryptoModule.createAesCbcCryptoModule("enigma", false).encryptString("""{"message":"m"}""")
        assertSkipped(rawEvent(JsonPrimitive(encrypted).toString(), type = TYPE_FILES))
    }

    @Test
    fun `encrypted file event with a different key is skipped`() {
        config.cryptoModule = CryptoModule.createAesCbcCryptoModule("another", false)
        val encrypted = CryptoModule.createAesCbcCryptoModule("enigma", false).encryptString("""{"message":"m"}""")
        assertSkipped(rawEvent(JsonPrimitive(encrypted).toString(), type = TYPE_FILES))
    }

    @Test
    fun `message decrypted to invalid JSON is skipped`() {
        val crypto = CryptoModule.createAesCbcCryptoModule("enigma", false)
        config.cryptoModule = crypto
        assertSkipped(rawEvent(JsonPrimitive(crypto.encryptString("{")).toString()))
    }

    @Test
    fun `push payload with an object in pn_other is skipped`() {
        config.cryptoModule = CryptoModule.createAesCbcCryptoModule("enigma", false)
        assertSkipped(rawEvent("""{"pn_other":{}}"""))
    }

    @Test
    fun `presence event that is not an object is skipped`() {
        assertSkipped(rawEvent("\"x\"", channel = "ch1-pnpres"))
    }

    private fun assertSkipped(badEvent: String) {
        stubReceive(HANDSHAKE_TT, event("m1", timetoken = 11), badEvent, event("m3", timetoken = 13), next = 3)
        // reached only if the cursor moves past the skipped event
        stubReceive(3, marker())

        subscribeAndAwaitMarker("ch1", withPresence = true)

        assertEquals(listOf("m1", "m3", MARKER), listener.texts())
        assertEquals("the skipped event must not be delivered", 3, listener.events.size)
        listener.assertNoUnexpectedDisconnect()
    }

    @Test
    fun `log about a skipped event identifies it without its payload`() {
        val warnings = ConcurrentLinkedQueue<String>()
        config.customLoggers =
            listOf(
                object : CustomLogger {
                    override fun warn(logMessage: LogMessage) {
                        warnings.add(logMessage.message.toString())
                    }
                },
            )
        stubReceive(HANDSHAKE_TT, rawEvent("\"private-content\"", timetoken = 12345, type = TYPE_FILES), marker())

        subscribeAndAwaitMarker("ch1")

        val warning = warnings.single { it.contains("12345") }
        assertTrue(warning, warning.contains("ch1"))
        assertFalse(warning, warnings.any { it.contains("private-content") })
    }
    //endregion

    private fun subscribeAndAwaitMarker(vararg channels: String, withPresence: Boolean = false) {
        pubnub.addListener(listener)
        pubnub.subscribe(channels = channels.toList(), withPresence = withPresence)
        listener.awaitText(MARKER)
    }

    override fun onBefore() {
        super.onBefore()
        stubFor(
            get(urlPathMatching("/v2/presence/.*"))
                .willReturn(aResponse().withBody("""{"message":"OK","service":"Presence","status":200}""")),
        )
        stubReceive(0, next = HANDSHAKE_TT, delayMs = 0)
        // after the last response of a test: nothing more to receive
        stubReceive(LAST_TT, next = LAST_TT)
    }

    /** Response to a subscribe request with `tt` = [timetoken]. A response without events is delayed like a long-poll. */
    private fun stubReceive(
        timetoken: Int,
        vararg events: String,
        next: Int = LAST_TT,
        delayMs: Int =
            if (events.isEmpty()) {
                300
            } else {
                0
            },
    ) {
        stubFor(
            get(urlPathMatching("/v2/subscribe/mySubscribeKey/.*/0"))
                .withQueryParam("tt", equalTo("$timetoken"))
                .willReturn(
                    aResponse()
                        .withFixedDelay(delayMs)
                        .withBody("""{"t":{"t":"$next","r":1},"m":[${events.joinToString(",")}]}"""),
                ),
        )
    }

    private fun marker() = event(MARKER, timetoken = 1_000)

    private fun event(
        text: String,
        timetoken: Long = 10,
        channel: String = "ch1",
        match: String = channel,
        publisher: String? = "client-1",
    ) = rawEvent("\"$text\"", timetoken, channel, match, publisher = publisher)

    /** A null [publisher] leaves out the `i` field. */
    private fun rawEvent(
        payload: String,
        timetoken: Long = 12,
        channel: String = "ch1",
        match: String = channel,
        type: Int? = null,
        publisher: String? = "client-1",
    ): String {
        val issuingClientId = publisher?.let { "\"i\":\"$it\"," }.orEmpty()
        return """{"a":"4","f":0,$issuingClientId"p":{"t":"$timetoken","r":1},"k":"mySubscribeKey","c":"$channel","b":"$match","e":$type,"d":$payload}"""
    }

    private companion object {
        const val HANDSHAKE_TT = 2
        const val LAST_TT = 9_999
        const val MARKER = "marker"
    }
}

private class RecordingListener : SubscribeCallback() {
    val events = ConcurrentLinkedQueue<PNEvent>()
    private val statuses = ConcurrentLinkedQueue<PNStatus>()

    fun messages() = events.filterIsInstance<PNMessageResult>()

    fun texts(): List<String> = messages().map { it.message.asString }

    fun awaitText(text: String) {
        Awaitility.await("message '$text'").atMost(5, TimeUnit.SECONDS).until {
            messages().any { it.message.isJsonPrimitive && it.message.asString == text }
        }
    }

    fun assertNoUnexpectedDisconnect() {
        assertTrue("$statuses", statuses.none { it.category == PNStatusCategory.PNUnexpectedDisconnectCategory })
    }

    override fun status(pubnub: PubNub, status: PNStatus) {
        statuses.add(status)
    }

    override fun message(pubnub: PubNub, result: PNMessageResult) {
        events.add(result)
    }

    override fun presence(pubnub: PubNub, result: PNPresenceEventResult) {
        events.add(result)
    }

    override fun signal(pubnub: PubNub, result: PNSignalResult) {
        events.add(result)
    }

    override fun messageAction(pubnub: PubNub, result: PNMessageActionResult) {
        events.add(result)
    }

    override fun objects(pubnub: PubNub, result: PNObjectEventResult) {
        events.add(result)
    }

    override fun dataSync(pubnub: PubNub, result: PNDataSyncEventResult) {
        events.add(result)
    }

    override fun file(pubnub: PubNub, result: PNFileEventResult) {
        events.add(result)
    }
}
