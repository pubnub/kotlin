package com.pubnub.internal.subscribe.eventengine.effect.effectprovider

import com.pubnub.api.endpoints.remoteaction.RemoteAction
import com.pubnub.api.endpoints.remoteaction.map
import com.pubnub.api.logging.LogMessage
import com.pubnub.api.logging.LogMessageContent
import com.pubnub.internal.PubNubImpl
import com.pubnub.internal.endpoints.pubsub.SubscribeEndpoint
import com.pubnub.internal.logging.LoggerManager
import com.pubnub.internal.managers.DuplicationManager
import com.pubnub.internal.models.server.SubscribeMessage
import com.pubnub.internal.subscribe.eventengine.data.ReceivedEvent
import com.pubnub.internal.subscribe.eventengine.effect.ReceiveMessagesResult
import com.pubnub.internal.subscribe.eventengine.event.SubscriptionCursor
import com.pubnub.internal.workers.SubscribeMessageProcessor

internal class ReceiveMessagesProviderImpl(
    val pubNub: PubNubImpl,
    val messageProcessor: SubscribeMessageProcessor,
    private val duplicationManager: DuplicationManager,
) : ReceiveMessagesProvider {
    private val log = LoggerManager.instance.getLogger(pubNub.logConfig, this::class.java)

    override fun getReceiveMessagesRemoteAction(
        channels: Set<String>,
        channelGroups: Set<String>,
        subscriptionCursor: SubscriptionCursor,
    ): RemoteAction<ReceiveMessagesResult> {
        val subscribe = SubscribeEndpoint(pubNub)
        subscribe.channels = channels.toList()
        subscribe.channelGroups = channelGroups.toList()
        subscribe.timetoken = subscriptionCursor.timetoken
        subscribe.region = subscriptionCursor.region
        subscribe.filterExpression = pubNub.configuration.filterExpression.ifBlank { null }
        return subscribe.map {
            ReceiveMessagesResult(
                it.messages.mapNotNull(::processOrSkip),
                SubscriptionCursor(it.metadata.timetoken, it.metadata.region),
            )
        }
    }

    /**
     * An event that can't be parsed is skipped, so that it doesn't block the other events of the response. Other
     * errors, e.g. OutOfMemoryError, fail the whole response: the cursor stays and the event can be fetched again.
     */
    @Suppress("TooGenericExceptionCaught") // whatever is wrong with one event, the others must be delivered
    private fun processOrSkip(message: SubscribeMessage): ReceivedEvent? {
        return try {
            val dedupKey = duplicationManager.keyOf(message) // must be computed before decryption
            messageProcessor.processIncomingPayload(message)?.let { event ->
                ReceivedEvent(event, dedupKey, message.subscriptionMatch)
            }
        } catch (e: Exception) {
            logSkipped(message, e)
            null
        } catch (e: StackOverflowError) {
            logSkipped(message, e) // extremely nested payload
            null
        }
    }

    // No payload or exception message here, they may contain user data.
    private fun logSkipped(message: SubscribeMessage, cause: Throwable) {
        log.warn(
            LogMessage(
                message = LogMessageContent.Text(
                    "Unable to parse event on channel ${message.channel}, " +
                        "timetoken ${message.publishMetaData?.publishTimetoken}, " +
                        "type e=${message.type}: ${cause.javaClass.simpleName}; skipping event",
                ),
            ),
        )
    }
}
