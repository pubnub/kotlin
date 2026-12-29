package com.pubnub.internal.workers

import com.google.gson.Gson
import com.pubnub.api.PubNub
import com.pubnub.api.UserId
import com.pubnub.api.logging.LogConfig
import com.pubnub.api.models.consumer.pubsub.files.PNFileEventResult
import com.pubnub.api.v2.callbacks.EventEmitter
import com.pubnub.api.v2.callbacks.EventListener
import com.pubnub.api.v2.subscriptions.Subscription
import com.pubnub.api.v2.subscriptions.SubscriptionCursor
import com.pubnub.internal.PubNubImpl
import com.pubnub.internal.models.server.SubscribeMessage
import com.pubnub.internal.v2.PNConfigurationImpl
import com.pubnub.internal.v2.subscription.SubscriptionInternal
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Delivery tests for file events (`e=4`): a subscribe frame goes through the real [SubscribeMessageProcessor] and
 * is announced to real subscriptions, so both the parsed `subscription` and the subscription filters are covered.
 */
class SubscribeMessageProcessorFileTest {
    private val pubnub = PubNubImpl(PNConfigurationImpl.Builder(userId = UserId("test"), "sub-key").build())
    private val processor = SubscribeMessageProcessor(
        pubnub = pubnub,
        logConfig = LogConfig("testPnInstanceId", "testUserId"),
    )

    @After
    fun tearDown() {
        pubnub.forceDestroy()
    }

    @Test
    fun `file event reaches a channel group subscription`() {
        val groupSubscription = pubnub.channelGroup("grp").subscription()
        val groupEvents = groupSubscription.recordFileEvents()
        val setEvents = pubnub.subscriptionSetOf(setOf(groupSubscription)).recordFileEvents()
        val clientEvents = pubnub.recordFileEvents()
        groupSubscription.activate()

        receiveFileEvent(channel = "ch1", subscriptionMatch = "grp")

        assertDeliveredOnce("channel group subscription", expectedSubscription = "grp", groupEvents)
        assertDeliveredOnce("subscription set", expectedSubscription = "grp", setEvents)
        assertDeliveredOnce("client listener", expectedSubscription = "grp", clientEvents)
    }

    @Test
    fun `file event matched by a wildcard has the wildcard as subscription`() {
        val wildcardSubscription = pubnub.channel("foo.*").subscription()
        val wildcardEvents = wildcardSubscription.recordFileEvents()
        wildcardSubscription.activate()

        receiveFileEvent(channel = "foo.bar", subscriptionMatch = "foo.*")

        assertDeliveredOnce("wildcard subscription", expectedSubscription = "foo.*", wildcardEvents)
    }

    @Test
    fun `file event matched directly has no subscription`() {
        val channelSubscription = pubnub.channel("ch1").subscription()
        val channelEvents = channelSubscription.recordFileEvents()
        val clientEvents = pubnub.recordFileEvents()
        channelSubscription.activate()

        receiveFileEvent(channel = "ch1", subscriptionMatch = "ch1")

        assertDeliveredOnce("channel subscription", expectedSubscription = null, channelEvents)
        assertDeliveredOnce("client listener", expectedSubscription = null, clientEvents)
    }

    private fun receiveFileEvent(channel: String, subscriptionMatch: String) {
        val frame =
            """
            {"a":"1","f":0,"e":4,"i":"client-1","p":{"t":"17000393136828867","r":43},
             "k":"sub-key","c":"$channel","b":"$subscriptionMatch",
             "d":{"message":"hello","file":{"id":"file-id","name":"file.txt"}}}
            """.trimIndent()
        val event = processor.processIncomingPayload(Gson().fromJson(frame, SubscribeMessage::class.java))
        pubnub.listenerManager.announce(event as PNFileEventResult)
    }

    /** Makes the subscription accept events without starting the subscribe loop, so no request is sent. */
    private fun Subscription.activate() = (this as SubscriptionInternal).onSubscriptionActive(SubscriptionCursor(0L))

    private fun EventEmitter.recordFileEvents(): List<PNFileEventResult> {
        val events = mutableListOf<PNFileEventResult>()
        addListener(
            object : EventListener {
                override fun file(pubnub: PubNub, result: PNFileEventResult) {
                    events.add(result)
                }
            },
        )
        return events
    }

    private fun assertDeliveredOnce(
        receiver: String,
        expectedSubscription: String?,
        events: List<PNFileEventResult>,
    ) {
        assertEquals("Number of file events delivered to the $receiver", 1, events.size)
        assertEquals("`subscription` seen by the $receiver", expectedSubscription, events.single().subscription)
    }
}
