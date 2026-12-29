package com.pubnub.internal.subscribe.eventengine.effect

import com.pubnub.api.logging.LogConfig
import com.pubnub.api.logging.LogMessage
import com.pubnub.api.logging.LogMessageContent
import com.pubnub.api.models.consumer.pubsub.PNMessageResult
import com.pubnub.api.models.consumer.pubsub.PNPresenceEventResult
import com.pubnub.api.models.consumer.pubsub.PNSignalResult
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncEventResult
import com.pubnub.api.models.consumer.pubsub.files.PNFileEventResult
import com.pubnub.api.models.consumer.pubsub.message_actions.PNMessageActionResult
import com.pubnub.api.models.consumer.pubsub.objects.PNObjectEventResult
import com.pubnub.internal.eventengine.Effect
import com.pubnub.internal.logging.LoggerManager
import com.pubnub.internal.managers.DuplicationManager
import com.pubnub.internal.subscribe.eventengine.data.ReceivedEvent

internal class EmitMessagesEffect(
    private val messagesConsumer: MessagesConsumer,
    private val duplicationManager: DuplicationManager,
    private val messages: List<ReceivedEvent>,
    private val logConfig: LogConfig,
) : Effect {
    private val log = LoggerManager.instance.getLogger(logConfig, this::class.java)

    override fun runEffect() {
        log.trace(
            LogMessage(
                message = LogMessageContent.Text("Running EmitMessagesEffect: Emitting ${messages.size} messages to consumers"),
            )
        )
        for (receivedEvent in messages) {
            try {
                // Recorded here and not while parsing, because a parsed response can still be dropped by the engine.
                if (!duplicationManager.recordIfNew(receivedEvent.dedupKey)) {
                    logDuplicate(receivedEvent)
                    continue
                }
                when (val message = receivedEvent.event) {
                    is PNMessageResult -> messagesConsumer.announce(message)
                    is PNPresenceEventResult -> messagesConsumer.announce(message)
                    is PNSignalResult -> messagesConsumer.announce(message)
                    is PNMessageActionResult -> messagesConsumer.announce(message)
                    is PNObjectEventResult -> messagesConsumer.announce(message)
                    is PNDataSyncEventResult -> messagesConsumer.announce(message)
                    is PNFileEventResult -> messagesConsumer.announce(message)
                }
            } catch (_: Throwable) {
                // ignore
            }
        }
    }

    private fun logDuplicate(receivedEvent: ReceivedEvent) {
        log.debug(
            LogMessage(
                message = LogMessageContent.Text(
                    "Dropping duplicate event on channel ${receivedEvent.dedupKey?.channel}, " +
                        "timetoken ${receivedEvent.dedupKey?.timetoken}, " +
                        "subscription match ${receivedEvent.match}",
                ),
            )
        )
    }
}
