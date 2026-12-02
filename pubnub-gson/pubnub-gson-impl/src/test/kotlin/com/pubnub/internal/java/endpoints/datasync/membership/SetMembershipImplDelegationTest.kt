package com.pubnub.internal.java.endpoints.datasync.membership

import com.pubnub.api.PubNub
import com.pubnub.api.datasync.DataSync
import com.pubnub.api.endpoints.datasync.membership.SetMembership
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

/**
 * Pins the positional delegation from the Java `SetMembership` builder to the Kotlin `DataSync.setMembership`:
 * every setter must land on the matching Kotlin parameter (swapping `channelId` / `userId`, both `String?`, would
 * compile).
 */
class SetMembershipImplDelegationTest {
    private val pubNub: PubNub = mockk()
    private val dataSync: DataSync = mockk()
    private val endpoint: SetMembership = mockk(relaxed = true)

    init {
        every { pubNub.dataSync } returns dataSync
        every { dataSync.setMembership(any(), any(), any(), any(), any(), any(), any()) } returns endpoint
    }

    @Test
    fun all_setters_are_passed_to_the_kotlin_call_in_declared_order() {
        SetMembershipImpl("id-1", 3, pubNub)
            .status("st")
            .payload(mapOf("k" to "v"))
            .ifMatch("etag-1")
            .channelId("ch-side")
            .userId("user-side")
            .createRemoteAction()

        verify(exactly = 1) {
            dataSync.setMembership("id-1", 3, "st", mapOf("k" to "v"), "etag-1", "ch-side", "user-side")
        }
    }

    @Test
    fun unset_optionals_are_passed_as_null() {
        SetMembershipImpl("id-1", 1, pubNub).createRemoteAction()

        verify(exactly = 1) { dataSync.setMembership("id-1", 1, null, null, null, null, null) }
    }
}
