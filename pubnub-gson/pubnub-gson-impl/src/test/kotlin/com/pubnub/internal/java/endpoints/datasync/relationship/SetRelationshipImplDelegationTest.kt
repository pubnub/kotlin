package com.pubnub.internal.java.endpoints.datasync.relationship

import com.pubnub.api.PubNub
import com.pubnub.api.datasync.DataSync
import com.pubnub.api.endpoints.datasync.relationship.SetRelationship
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

/**
 * Pins the positional delegation from the Java `SetRelationship` builder to the Kotlin `DataSync.setRelationship`:
 * every setter must land on the matching Kotlin parameter (swapping `entityAId` / `entityBId` / `className`, all
 * `String?`, would compile).
 */
class SetRelationshipImplDelegationTest {
    private val pubNub: PubNub = mockk()
    private val dataSync: DataSync = mockk()
    private val endpoint: SetRelationship = mockk(relaxed = true)

    init {
        every { pubNub.dataSync } returns dataSync
        every { dataSync.setRelationship(any(), any(), any(), any(), any(), any(), any(), any()) } returns endpoint
    }

    @Test
    fun all_setters_are_passed_to_the_kotlin_call_in_declared_order() {
        SetRelationshipImpl("id-1", 3, pubNub)
            .status("st")
            .payload(mapOf("k" to "v"))
            .ifMatch("etag-1")
            .entityAId("a-side")
            .entityBId("b-side")
            .className("rel-cls")
            .createRemoteAction()

        verify(exactly = 1) {
            dataSync.setRelationship("id-1", 3, "st", mapOf("k" to "v"), "etag-1", "a-side", "b-side", "rel-cls")
        }
    }

    @Test
    fun unset_optionals_are_passed_as_null() {
        SetRelationshipImpl("id-1", 1, pubNub).createRemoteAction()

        verify(exactly = 1) { dataSync.setRelationship("id-1", 1, null, null, null, null, null, null) }
    }
}
