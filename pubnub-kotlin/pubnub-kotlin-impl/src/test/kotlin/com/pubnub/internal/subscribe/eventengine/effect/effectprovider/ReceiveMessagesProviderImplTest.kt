package com.pubnub.internal.subscribe.eventengine.effect.effectprovider

import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching
import com.pubnub.api.PubNubException
import com.pubnub.api.legacy.BaseTest
import com.pubnub.api.models.consumer.pubsub.PNMessageResult
import com.pubnub.api.v2.callbacks.Result
import com.pubnub.internal.managers.DuplicationManager
import com.pubnub.internal.models.server.SubscribeMessage
import com.pubnub.internal.subscribe.eventengine.effect.ReceiveMessagesResult
import com.pubnub.internal.subscribe.eventengine.event.SubscriptionCursor
import com.pubnub.internal.workers.SubscribeMessageProcessor
import io.mockk.every
import io.mockk.spyk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class ReceiveMessagesProviderImplTest : BaseTest() {
    private val messageProcessor by lazy { spyk(SubscribeMessageProcessor(pubnub, pubnub.logConfig)) }
    private val provider by lazy {
        ReceiveMessagesProviderImpl(pubnub, messageProcessor, DuplicationManager(pubnub.configuration))
    }

    override fun onBefore() {
        super.onBefore()
        stubFor(
            get(urlPathMatching("/v2/subscribe/mySubscribeKey/ch1/0")).willReturn(
                aResponse().withBody("""{"t":{"t":"20","r":1},"m":[${event("m1", 11)},${event("m2", 12)},${event("m3", 13)}]}"""),
            ),
        )
    }

    /** The engine drops a response that arrives after e.g. `disconnect()`, and the same events are fetched again. */
    @Test
    fun `events of a response fetched again are not filtered out while parsing`() {
        val first = receive().getOrNull()!!
        val second = receive().getOrNull()!!

        assertEquals(listOf("m1", "m2", "m3"), first.texts())
        assertEquals(first, second)
    }

    @Test
    fun `StackOverflowError skips only the event that caused it`() {
        every { messageProcessor.processIncomingPayload(match { it.isM2() }) } throws StackOverflowError()

        val result = receive().getOrNull()!!

        assertEquals(listOf("m1", "m3"), result.texts())
        assertEquals(SubscriptionCursor(20, "1"), result.subscriptionCursor)
    }

    @Test
    fun `OutOfMemoryError fails the whole response, which can be fetched again`() {
        every { messageProcessor.processIncomingPayload(match { it.isM2() }) } throws OutOfMemoryError() andThenAnswer { callOriginal() }

        val failed = receive()
        val fetchedAgain = receive().getOrNull()!!

        assertTrue(failed.exceptionOrNull() is PubNubException)
        assertEquals(listOf("m1", "m2", "m3"), fetchedAgain.texts())
    }

    private fun receive(): Result<ReceiveMessagesResult> {
        val future = CompletableFuture<Result<ReceiveMessagesResult>>()
        provider.getReceiveMessagesRemoteAction(setOf("ch1"), emptySet(), SubscriptionCursor(10, "1"))
            .async { future.complete(it) }
        return future.get(5, TimeUnit.SECONDS)
    }

    private fun SubscribeMessage.isM2() = payload?.asString == "m2"

    private fun ReceiveMessagesResult.texts() = messages.map { (it.event as PNMessageResult).message.asString }

    private fun event(text: String, timetoken: Long) =
        """{"a":"4","f":0,"i":"client-1","p":{"t":"$timetoken","r":1},"k":"mySubscribeKey","c":"ch1","b":"ch1","d":"$text"}"""
}
