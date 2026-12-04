package com.pubnub.kmp

import com.pubnub.api.PubNub
import com.pubnub.api.UserId
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncEventResult
import com.pubnub.api.v2.createPNConfiguration
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

/** `onDataSync` on a Subscription and a SubscriptionSet is wired to Swift instead of hitting `error("Not supported")`. */
class AppleOnDataSyncTest {
    private lateinit var pubnub: PubNub

    @BeforeTest
    fun before() {
        pubnub = createPubNub(createPNConfiguration(UserId("datasync-apple-test"), "demo", "demo", authToken = null))
    }

    @AfterTest
    fun after() {
        pubnub.destroy()
    }

    @Test
    fun subscriptionSetOnDataSyncCanBeSetAndCleared() {
        val set = pubnub.subscriptionSetOf(channels = setOf("ds-apple-a", "ds-apple-b"))
        val callback: (PNDataSyncEventResult) -> Unit = {}

        set.onDataSync = callback
        assertSame(callback, set.onDataSync)

        set.onDataSync = null
        assertNull(set.onDataSync)
    }

    @Test
    fun subscriptionOnDataSyncCanBeSetAndCleared() {
        val subscription = pubnub.dataSyncUser("ds-apple-u").subscription()
        val callback: (PNDataSyncEventResult) -> Unit = {}

        subscription.onDataSync = callback
        assertSame(callback, subscription.onDataSync)

        subscription.onDataSync = null
        assertNull(subscription.onDataSync)
    }
}
