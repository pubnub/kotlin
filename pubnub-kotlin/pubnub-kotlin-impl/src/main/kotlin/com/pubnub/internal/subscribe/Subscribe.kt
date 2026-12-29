package com.pubnub.internal.subscribe

import com.pubnub.api.PubNubError
import com.pubnub.api.PubNubException
import com.pubnub.internal.PubNubImpl
import com.pubnub.internal.eventengine.EffectDispatcher
import com.pubnub.internal.managers.DuplicationManager
import com.pubnub.internal.managers.ListenerManager
import com.pubnub.internal.managers.SubscribeEventEngineManager
import com.pubnub.internal.presence.eventengine.data.PresenceData
import com.pubnub.internal.subscribe.eventengine.SubscribeEventEngine
import com.pubnub.internal.subscribe.eventengine.configuration.EventEnginesConf
import com.pubnub.internal.subscribe.eventengine.data.SubscriptionData
import com.pubnub.internal.subscribe.eventengine.effect.SubscribeEffectFactory
import com.pubnub.internal.subscribe.eventengine.effect.effectprovider.HandshakeProviderImpl
import com.pubnub.internal.subscribe.eventengine.effect.effectprovider.ReceiveMessagesProviderImpl
import com.pubnub.internal.subscribe.eventengine.event.SubscribeEvent
import com.pubnub.internal.subscribe.eventengine.event.SubscribeEvent.SubscriptionChanged
import com.pubnub.internal.subscribe.eventengine.event.SubscribeEvent.SubscriptionRestored
import com.pubnub.internal.subscribe.eventengine.event.SubscriptionCursor
import com.pubnub.internal.workers.SubscribeMessageProcessor

internal const val PRESENCE_CHANNEL_SUFFIX = "-pnpres"

internal class Subscribe(
    private val subscribeEventEngineManager: SubscribeEventEngineManager,
    private val presenceData: PresenceData,
    private val subscriptionData: SubscriptionData = SubscriptionData(),
) {
    companion object {
        internal fun create(
            pubNub: PubNubImpl,
            listenerManager: ListenerManager,
            eventEnginesConf: EventEnginesConf,
            messageProcessor: SubscribeMessageProcessor,
            duplicationManager: DuplicationManager,
            presenceData: PresenceData,
            sendStateWithSubscribe: Boolean,
        ): Subscribe {
            val subscribeEventEngineManager =
                createAndStartSubscribeEventEngineManager(
                    pubNub,
                    messageProcessor,
                    duplicationManager,
                    eventEnginesConf,
                    listenerManager,
                    presenceData,
                    sendStateWithSubscribe,
                )

            return Subscribe(subscribeEventEngineManager, presenceData)
        }

        private fun createAndStartSubscribeEventEngineManager(
            pubNub: PubNubImpl,
            messageProcessor: SubscribeMessageProcessor,
            duplicationManager: DuplicationManager,
            eventEnginesConf: EventEnginesConf,
            listenerManager: ListenerManager,
            presenceData: PresenceData,
            sendStateWithSubscribe: Boolean,
        ): SubscribeEventEngineManager {
            val subscribeEffectFactory =
                SubscribeEffectFactory(
                    handshakeProvider = HandshakeProviderImpl(pubNub),
                    receiveMessagesProvider = ReceiveMessagesProviderImpl(pubNub, messageProcessor, duplicationManager),
                    subscribeEventSink = eventEnginesConf.subscribe.eventSink,
                    messagesConsumer = listenerManager,
                    duplicationManager = duplicationManager,
                    statusConsumer = listenerManager,
                    presenceData = presenceData,
                    sendStateWithSubscribe = sendStateWithSubscribe,
                    logConfig = pubNub.logConfig,
                    resetSubscribeConnection = pubNub.retrofitManager.subscribeConnectionTracker::closeIfHttp2,
                )

            val subscribeEventEngine =
                SubscribeEventEngine(
                    effectSink = eventEnginesConf.subscribe.effectSink,
                    eventSource = eventEnginesConf.subscribe.eventSource,
                    logConfig = pubNub.logConfig,
                )
            val subscribeEffectDispatcher =
                EffectDispatcher(
                    effectFactory = subscribeEffectFactory,
                    effectSource = eventEnginesConf.subscribe.effectSource,
                    logConfig = pubNub.logConfig,
                )

            val subscribeEventEngineManager =
                SubscribeEventEngineManager(
                    eventEngine = subscribeEventEngine,
                    effectDispatcher = subscribeEffectDispatcher,
                    eventSink = eventEnginesConf.subscribe.eventSink,
                ).apply {
                    start()
                }
            return subscribeEventEngineManager
        }
    }

    @Synchronized
    fun subscribe(
        channels: Set<String>,
        channelGroups: Set<String>,
        withPresence: Boolean,
        withTimetoken: Long = 0L,
    ) {
        throwExceptionIfChannelAndChannelGroupIsMissing(channels, channelGroups)
        addChannelsToSubscriptionData(channels, withPresence)
        addChannelGroupsToSubscriptionData(channelGroups, withPresence)
        val channelsInLocalStorage = subscriptionData.channels
        val channelGroupsInLocalStorage = subscriptionData.channelGroups
        if (withTimetoken != 0L) {
            val subscriptionRestoredEvent =
                SubscriptionRestored(
                    channelsInLocalStorage,
                    channelGroupsInLocalStorage,
                    SubscriptionCursor(
                        withTimetoken,
                        region = null,
                        requestedByApp = true,
                    ), // we don't know region here. Subscribe response will return region.
                )
            subscribeEventEngineManager.addEventToQueue(subscriptionRestoredEvent)
        } else {
            subscribeEventEngineManager.addEventToQueue(
                SubscriptionChanged(
                    channelsInLocalStorage,
                    channelGroupsInLocalStorage,
                ),
            )
        }
    }

    @Synchronized
    fun unsubscribe(
        channels: Set<String> = emptySet(),
        channelGroups: Set<String> = emptySet(),
    ) {
        throwExceptionIfChannelAndChannelGroupIsMissing(channels, channelGroups)
        removeChannelsFromSubscriptionData(channels)
        removeChannelGroupsFromSubscriptionData(channelGroups)

        presenceData.channelStates.keys.removeAll(channels)

        if (subscriptionData.channels.size > 0 || subscriptionData.channelGroups.size > 0) {
            val channelsInLocalStorage = subscriptionData.channels
            val channelGroupsInLocalStorage = subscriptionData.channelGroups
            subscribeEventEngineManager.addEventToQueue(
                SubscriptionChanged(
                    channelsInLocalStorage,
                    channelGroupsInLocalStorage,
                ),
            )
        } else {
            subscribeEventEngineManager.addEventToQueue(SubscribeEvent.UnsubscribeAll)
        }
    }

    @Synchronized
    fun unsubscribeAll() {
        removeAllChannelsFromLocalStorage()
        removeAllChannelGroupsFromLocalStorage()
        presenceData.channelStates.clear()
        subscribeEventEngineManager.addEventToQueue(SubscribeEvent.UnsubscribeAll)
    }

    @Synchronized
    fun getSubscribedChannels(): List<String> {
        return subscriptionData.channels.toList().filter { !it.endsWith(PRESENCE_CHANNEL_SUFFIX) }
    }

    @Synchronized
    fun getSubscribedChannelGroups(): List<String> {
        return subscriptionData.channelGroups.toList().filter { !it.endsWith(PRESENCE_CHANNEL_SUFFIX) }
    }

    fun disconnect() {
        subscribeEventEngineManager.addEventToQueue(SubscribeEvent.Disconnect)
    }

    fun reconnect(timetoken: Long = 0L) {
        val event =
            if (timetoken != 0L) {
                SubscribeEvent.Reconnect(SubscriptionCursor(timetoken, region = null, requestedByApp = true))
            } else {
                SubscribeEvent.Reconnect()
            }
        subscribeEventEngineManager.addEventToQueue(event)
    }

    @Synchronized
    fun destroy() {
        disconnect()
        subscribeEventEngineManager.stop()
    }

    private fun throwExceptionIfChannelAndChannelGroupIsMissing(
        channels: Set<String>,
        channelGroups: Set<String>,
    ) {
        if (channels.isEmpty() && channelGroups.isEmpty()) {
            throw PubNubException(PubNubError.CHANNEL_OR_CHANNEL_GROUP_MISSING)
        }
    }

    private fun addChannelsToSubscriptionData(
        channels: Set<String>,
        withPresence: Boolean,
    ) {
        subscriptionData.channels.addAll(channels)
        if (withPresence) {
            channels.forEach {
                val presenceChannel = "$it$PRESENCE_CHANNEL_SUFFIX"
                subscriptionData.channels.add(presenceChannel)
            }
        }
    }

    private fun addChannelGroupsToSubscriptionData(
        channelGroups: Set<String>,
        withPresence: Boolean,
    ) {
        subscriptionData.channelGroups.addAll(channelGroups)
        if (withPresence) {
            channelGroups.forEach {
                val presenceChannelGroup = "$it$PRESENCE_CHANNEL_SUFFIX"
                subscriptionData.channelGroups.add(presenceChannelGroup)
            }
        }
    }

    private fun removeChannelGroupsFromSubscriptionData(channelGroups: Set<String>) {
        subscriptionData.channelGroups.removeAll(channelGroups)
    }

    private fun removeChannelsFromSubscriptionData(channels: Set<String>) {
        subscriptionData.channels.removeAll(channels)
    }

    private fun removeAllChannelsFromLocalStorage() {
        subscriptionData.channels.clear()
    }

    private fun removeAllChannelGroupsFromLocalStorage() {
        subscriptionData.channelGroups.clear()
    }
}
