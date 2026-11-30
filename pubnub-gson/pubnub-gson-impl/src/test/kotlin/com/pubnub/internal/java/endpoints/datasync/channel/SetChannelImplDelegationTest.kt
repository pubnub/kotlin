package com.pubnub.internal.java.endpoints.datasync.channel

import com.pubnub.api.PubNub
import com.pubnub.api.datasync.DataSync
import com.pubnub.api.endpoints.datasync.channel.SetChannel
import com.pubnub.api.java.models.consumer.datasync.PNDataSyncClassLevel
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

/**
 * Pins the positional delegation from the Java `SetChannel` builder to the Kotlin `DataSync.setChannel`: every
 * setter must land on the matching Kotlin parameter (a swap of two same-typed `String?` arguments would compile).
 */
class SetChannelImplDelegationTest {
    private val pubNub: PubNub = mockk()
    private val dataSync: DataSync = mockk()
    private val endpoint: SetChannel = mockk(relaxed = true)

    init {
        every { pubNub.dataSync } returns dataSync
        every { dataSync.setChannel(any(), any(), any(), any(), any(), any(), any()) } returns endpoint
    }

    @Test
    fun all_setters_are_passed_to_the_kotlin_call_in_declared_order() {
        SetChannelImpl("id-1", 3, pubNub)
            .status("st")
            .payload(mapOf("k" to "v"))
            .ifMatch("etag-1")
            .className("cls-x")
            .classLevel(PNDataSyncClassLevel.SUBKEY)
            .createRemoteAction()

        verify(exactly = 1) {
            dataSync.setChannel(
                "id-1",
                3,
                "st",
                mapOf("k" to "v"),
                "etag-1",
                "cls-x",
                com.pubnub.api.models.consumer.datasync.PNDataSyncClassLevel.SUBKEY,
            )
        }
    }

    @Test
    fun every_java_class_level_maps_to_the_kotlin_constant_of_the_same_name() {
        PNDataSyncClassLevel.values().forEach { level ->
            SetChannelImpl("id-1", 1, pubNub).classLevel(level).createRemoteAction()

            verify(exactly = 1) {
                dataSync.setChannel(
                    "id-1",
                    1,
                    null,
                    null,
                    null,
                    null,
                    com.pubnub.api.models.consumer.datasync.PNDataSyncClassLevel.valueOf(level.name),
                )
            }
        }
    }

    @Test
    fun unset_optionals_are_passed_as_null() {
        SetChannelImpl("id-1", 1, pubNub).createRemoteAction()

        verify(exactly = 1) { dataSync.setChannel("id-1", 1, null, null, null, null, null) }
    }
}
