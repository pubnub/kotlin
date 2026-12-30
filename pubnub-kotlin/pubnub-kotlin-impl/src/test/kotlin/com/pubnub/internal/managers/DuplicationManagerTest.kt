package com.pubnub.internal.managers

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.pubnub.api.UserId
import com.pubnub.api.v2.PNConfiguration
import com.pubnub.internal.models.server.SubscribeMessage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DuplicationManagerTest {
    private val gson = Gson()

    private fun manager(
        cacheSize: Int = 100,
        dedup: Boolean = true,
    ) = DuplicationManager(
        PNConfiguration.builder(UserId("user"), "demo") {
            maximumMessagesCacheSize = cacheSize
            dedupOnSubscribe = dedup
        }.build(),
    )

    private fun message(
        payload: String = "\"m\"",
        channel: String? = "ch",
        timetoken: Long? = 1L,
        publisher: String? = "user",
    ): SubscribeMessage =
        gson.fromJson(
            """{"c":${gson.toJson(channel)},"i":${gson.toJson(publisher)},"p":{"t":$timetoken,"r":1},"d":$payload}""",
            SubscribeMessage::class.java,
        )

    private fun key(timetoken: Long) = DedupKey(timetoken, "ch", 0, "user")

    @Test
    fun `equal timetoken, channel, payload and publisher give an equal key`() {
        assertEquals(manager().keyOf(message()), manager().keyOf(message()))
    }

    @Test
    fun `timetoken, channel, payload and publisher are part of the key`() {
        val key = manager().keyOf(message())
        assertNotEquals(key, manager().keyOf(message(timetoken = 2)))
        assertNotEquals(key, manager().keyOf(message(channel = "ch2")))
        assertNotEquals(key, manager().keyOf(message(payload = "\"m2\"")))
        assertNotEquals(key, manager().keyOf(message(publisher = "user2")))
    }

    /** Differs from the shared SDK spec: two publishers can get the same timetoken on one channel. */
    @Test
    fun `publisher is part of the key`() {
        assertNotEquals(manager().keyOf(message(publisher = "alice")), manager().keyOf(message(publisher = "bob")))
    }

    @Test
    fun `missing publisher is a normal value in the key`() {
        val key = manager().keyOf(message(publisher = null))
        assertNotNull(key)
        assertEquals(key, manager().keyOf(message(publisher = null)))
        assertNotEquals(key, manager().keyOf(message(publisher = "user")))
    }

    @Test
    fun `integers above 2 to the 53rd stay distinct`() {
        assertNotEquals(
            manager().keyOf(message(payload = "9007199254740992")),
            manager().keyOf(message(payload = "9007199254740993")),
        )
    }

    @Test
    fun `event without a timetoken or a channel has no key`() {
        assertNull(manager().keyOf(message(timetoken = null)))
        assertNull(manager().keyOf(message(channel = null)))
    }

    @Test
    fun `event without a payload has a key`() {
        assertNotNull(manager().keyOf(message(payload = "null")))
    }

    @Test
    fun `payload too deep to be hashed has no key`() {
        var nested: JsonElement = JsonParser.parseString("1")
        repeat(200_000) { nested = JsonArray().apply { add(nested) } }
        assertNull(manager().keyOf(message().copy(payload = nested)))
    }

    @Test
    fun `disabled de-duplication gives no keys and records nothing`() {
        listOf(manager(cacheSize = 0), manager(cacheSize = -1), manager(dedup = false)).forEach { manager ->
            assertNull(manager.keyOf(message()))
            assertTrue(manager.recordIfNew(key(1)))
            assertTrue(manager.recordIfNew(key(1)))
        }
    }

    @Test
    fun `null key is always new`() {
        val manager = manager()
        assertTrue(manager.recordIfNew(null))
        assertTrue(manager.recordIfNew(null))
    }

    @Test
    fun `oldest key is evicted first and a repeat does not refresh a key`() {
        val manager = manager(cacheSize = 2)
        assertTrue(manager.recordIfNew(key(1)))
        assertTrue(manager.recordIfNew(key(2)))
        assertFalse(manager.recordIfNew(key(1)))

        assertTrue(manager.recordIfNew(key(3))) // evicts 1 in spite of the repeat above

        assertFalse(manager.recordIfNew(key(2)))
        assertFalse(manager.recordIfNew(key(3)))
        assertTrue(manager.recordIfNew(key(1)))
    }

    @Test
    fun `cleared history makes keys new again`() {
        val manager = manager()
        manager.recordIfNew(key(1))

        manager.clearHistory()

        assertTrue(manager.recordIfNew(key(1)))
    }
}
