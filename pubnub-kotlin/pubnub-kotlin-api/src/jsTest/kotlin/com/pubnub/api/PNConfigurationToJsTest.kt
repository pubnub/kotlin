package com.pubnub.api

import com.pubnub.api.v2.createPNConfiguration
import kotlin.test.Test
import kotlin.test.assertEquals

class PNConfigurationToJsTest {
    @Test
    fun maximumMessagesCacheSizeIsPassedWhenSet() {
        val config = createPNConfiguration(UserId("user"), "sub", "pub", authToken = "token", maximumMessagesCacheSize = 0)

        val jsConfig = config.toJs()

        assertEquals(0, jsConfig.maximumMessagesCacheSize)
        assertEquals("user", jsConfig.userId)
        assertEquals("sub", jsConfig.subscribeKey)
        assertEquals("pub", jsConfig.publishKey)
        assertEquals("token", config.authToken)
    }

    @Test
    fun maximumMessagesCacheSizeIsUndefinedWhenNotSet() {
        val jsConfig = createPNConfiguration(UserId("user"), "sub", "pub", authToken = null).toJs()

        assertEquals("undefined", jsTypeOf(jsConfig.asDynamic().maximumMessagesCacheSize))
    }
}
