package com.pubnub.internal.v2.entities

import com.pubnub.api.PubNub
import com.pubnub.api.models.consumer.access_manager.v3.DataSyncNamespace
import com.pubnub.api.v2.entities.DataSyncChannel
import com.pubnub.api.v2.entities.DataSyncEntity
import com.pubnub.api.v2.entities.DataSyncUser
import com.pubnub.api.v2.subscriptions.Subscription
import com.pubnub.api.v2.subscriptions.SubscriptionOptions

/*
 * JS / Apple DataSync handles. A handle subscribes to the plain PubSub ref channel resolved by
 * DataSyncNamespace.refChannel (the same rule as JVM's resolveDataSyncChannel and DataSyncGrant.subscribe).
 * Equality is on (handle type, pubnub, id), as on JVM.
 */

private fun PubNub.dataSyncSubscription(id: String, projection: String?, options: SubscriptionOptions): Subscription =
    channel(DataSyncNamespace.refChannel(id, projection)).subscription(options)

internal class DataSyncUserNonJvm(val pubnub: PubNub, override val id: String) : DataSyncUser {
    override fun subscription(options: SubscriptionOptions): Subscription =
        pubnub.dataSyncSubscription(id, null, options)

    override fun subscription(projection: String, options: SubscriptionOptions): Subscription =
        pubnub.dataSyncSubscription(id, projection, options)

    override fun equals(other: Any?): Boolean =
        this === other || (other is DataSyncUserNonJvm && pubnub == other.pubnub && id == other.id)

    override fun hashCode(): Int = 31 * pubnub.hashCode() + id.hashCode()
}

internal class DataSyncChannelNonJvm(val pubnub: PubNub, override val id: String) : DataSyncChannel {
    override fun subscription(options: SubscriptionOptions): Subscription =
        pubnub.dataSyncSubscription(id, null, options)

    override fun subscription(projection: String, options: SubscriptionOptions): Subscription =
        pubnub.dataSyncSubscription(id, projection, options)

    override fun equals(other: Any?): Boolean =
        this === other || (other is DataSyncChannelNonJvm && pubnub == other.pubnub && id == other.id)

    override fun hashCode(): Int = 31 * pubnub.hashCode() + id.hashCode()
}

internal class DataSyncEntityNonJvm(val pubnub: PubNub, override val id: String) : DataSyncEntity {
    override fun subscription(options: SubscriptionOptions): Subscription =
        pubnub.dataSyncSubscription(id, null, options)

    override fun subscription(projection: String, options: SubscriptionOptions): Subscription =
        pubnub.dataSyncSubscription(id, projection, options)

    override fun equals(other: Any?): Boolean =
        this === other || (other is DataSyncEntityNonJvm && pubnub == other.pubnub && id == other.id)

    override fun hashCode(): Int = 31 * pubnub.hashCode() + id.hashCode()
}
