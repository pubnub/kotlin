package com.pubnub.internal.subscribe.eventengine.event

import com.pubnub.api.PubNubException
import com.pubnub.internal.eventengine.Event
import com.pubnub.internal.subscribe.eventengine.data.ReceivedEvent

internal sealed class SubscribeEvent : Event {
    class SubscriptionChanged(channels: Set<String>, channelGroups: Set<String>) : SubscribeEvent() {
        val channels: Set<String> = channels.toSet()
        val channelGroups: Set<String> = channelGroups.toSet()
    }

    class SubscriptionRestored(
        channels: Set<String>,
        channelGroups: Set<String>,
        val subscriptionCursor: SubscriptionCursor,
    ) : SubscribeEvent() {
        val channels: Set<String> = channels.toSet()
        val channelGroups: Set<String> = channelGroups.toSet()
    }

    object Disconnect : SubscribeEvent()

    data class Reconnect(val subscriptionCursor: SubscriptionCursor? = null) : SubscribeEvent()

    object UnsubscribeAll : SubscribeEvent()

    data class HandshakeSuccess(val subscriptionCursor: SubscriptionCursor) : SubscribeEvent()

    data class HandshakeFailure(val reason: PubNubException) : SubscribeEvent()

    data class ReceiveSuccess(val messages: List<ReceivedEvent>, val subscriptionCursor: SubscriptionCursor) :
        SubscribeEvent()

    data class ReceiveFailure(val reason: PubNubException) : SubscribeEvent()
}
