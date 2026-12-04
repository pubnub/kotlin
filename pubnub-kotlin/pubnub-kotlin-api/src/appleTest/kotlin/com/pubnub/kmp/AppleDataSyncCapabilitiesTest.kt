package com.pubnub.kmp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppleDataSyncCapabilitiesTest {
    @Test
    fun linkedPodExposesTheSetSelectors() {
        assertTrue(AppleDataSyncCapabilities.setOperations)
    }

    @Test
    fun linkedPodExposesRemovedRelationshipIds() {
        assertTrue(AppleDataSyncCapabilities.removedRelationshipIds)
    }

    @Test
    fun missingSetOperationsNamesTheOp() {
        assertEquals(
            "DataSync setUser: this release requires the PubNubSwift 11.2.0 DataSync selectors, which the linked " +
                "PubNubSwift does not expose",
            AppleDataSyncCapabilities.missingSetOperations("setUser").message
        )
    }
}
