package com.pubnub.internal.managers

import com.google.gson.JsonElement
import com.pubnub.api.v2.PNConfiguration
import com.pubnub.internal.models.server.SubscribeMessage

internal data class DedupKey(
    val timetoken: Long,
    val channel: String,
    val payloadHash: Int,
    val publisher: String?,
)

internal class DuplicationManager(config: PNConfiguration) {
    private val maxSize =
        if (config.dedupOnSubscribe) {
            config.maximumMessagesCacheSize
        } else {
            0
        }
    private val history = LinkedHashSet<DedupKey>() // iterates in insertion order, so the first key is the oldest

    /**
     * Returns null if the event must not be de-duplicated. Call before decryption, which can modify the payload.
     */
    fun keyOf(message: SubscribeMessage): DedupKey? {
        val timetoken = message.publishMetaData?.publishTimetoken
        val channel = message.channel
        if (maxSize <= 0 || timetoken == null || channel == null) {
            return null
        }
        return hashOf(message.payload)?.let { payloadHash ->
            DedupKey(timetoken, channel, payloadHash, message.issuingClientId)
        }
    }

    // Uses JSON text instead of JsonElement.hashCode(), which is equal for e.g. {"a":"a"} and {"b":"b"}.
    private fun hashOf(payload: JsonElement?): Int? =
        try {
            payload.toString().hashCode()
        } catch (_: Exception) {
            null
        } catch (_: StackOverflowError) {
            null // extremely nested payload
        }

    /**
     * Returns false if [key] was already recorded. A null key is always new and is not stored.
     */
    @Synchronized
    fun recordIfNew(key: DedupKey?): Boolean {
        if (key == null || maxSize <= 0) {
            return true
        }
        val isNew = history.add(key)
        if (history.size > maxSize) {
            history.remove(history.first())
        }
        return isNew
    }

    @Synchronized
    fun clearHistory() = history.clear()
}
