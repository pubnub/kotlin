package com.pubnub.api

import com.pubnub.kmp.createJsObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import PubNub as PubNubJs

class ReconnectJsTest {
    private val calls = mutableListOf<PubNubJs.ReconnectParameters>()
    private val client = PubNubImpl(
        createJsObject<PubNubJs> {
            asDynamic().reconnect = { params: PubNubJs.ReconnectParameters -> calls.add(params) }
        }
    )

    @Test
    fun defaultReconnectKeepsTheSavedCursor() {
        client.reconnect()
        assertNull(calls.single().timetoken)
    }

    @Test
    fun zeroDoesNotOverrideTheSavedCursor() {
        client.reconnect(0L)
        assertNull(calls.single().timetoken)
    }

    @Test
    fun explicitTimetokenPreservesEveryDigit() {
        client.reconnect(17000000000000001L)
        assertEquals("17000000000000001", calls.single().timetoken)
    }
}
