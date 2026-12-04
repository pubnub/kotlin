package com.pubnub.api.datasync

import com.pubnub.api.models.consumer.datasync.PNDataSyncPage
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncChannel
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncEntity
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncMembership
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncRelationship
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncUser
import com.pubnub.kmp.fromDataSyncJs

/**
 * Reads npm `pubnub.dataSync.*` responses (npm 14.1.0: `{ status, data, meta? }`, `status` = the HTTP status code)
 * into the common result models. Runs inside `EndpointImpl`'s mapping, so a malformed response fails the future.
 */
internal object DataSyncJsResults {
    fun status(response: dynamic): Int = (response.status as Number).toInt()

    fun page(response: dynamic): PNDataSyncPage {
        val meta: dynamic = response.meta
        if (meta == null) {
            return PNDataSyncPage()
        }
        return PNDataSyncPage(
            cursor = meta.next_cursor as? String,
            hasNext = meta.has_next == true,
            limit = (meta.limit as? Number)?.toInt(),
        )
    }

    fun <T> list(response: dynamic, item: (dynamic) -> T): List<T> {
        val data: dynamic = response.data ?: return emptyList()
        val length = data.length as Int
        return List(length) { item(data[it]) }
    }

    fun entity(op: String, d: dynamic) = PNDataSyncEntity(
        id = d.id as String,
        className = d.entityClass as String,
        classVersion = (d.entityClassVersion as Number).toInt(),
        classLevel = d.entityClassLevel as? String,
        createdAt = d.createdAt as String,
        updatedAt = d.updatedAt as String,
        eTag = d.eTag as String,
        expiresAt = d.expiresAt as String,
        status = d.status as? String,
        payload = payload(op, d),
    )

    fun user(op: String, d: dynamic) = PNDataSyncUser(
        id = d.id as String,
        className = d.entityClass as String,
        classVersion = (d.entityClassVersion as Number).toInt(),
        classLevel = d.entityClassLevel as? String,
        createdAt = d.createdAt as String,
        updatedAt = d.updatedAt as String,
        eTag = d.eTag as String,
        expiresAt = d.expiresAt as String,
        status = d.status as? String,
        payload = payload(op, d),
    )

    fun channel(op: String, d: dynamic) = PNDataSyncChannel(
        id = d.id as String,
        className = d.entityClass as String,
        classVersion = (d.entityClassVersion as Number).toInt(),
        classLevel = d.entityClassLevel as? String,
        createdAt = d.createdAt as String,
        updatedAt = d.updatedAt as String,
        eTag = d.eTag as String,
        expiresAt = d.expiresAt as String,
        status = d.status as? String,
        payload = payload(op, d),
    )

    fun membership(op: String, d: dynamic) = PNDataSyncMembership(
        id = d.id as String,
        channelId = d.channelId as String,
        userId = d.userId as String,
        className = d.relationshipClass as String,
        classVersion = (d.relationshipClassVersion as Number).toInt(),
        createdAt = d.createdAt as String,
        updatedAt = d.updatedAt as String,
        eTag = d.eTag as String,
        expiresAt = d.expiresAt as String,
        status = d.status as? String,
        payload = payload(op, d),
    )

    fun relationship(op: String, d: dynamic) = PNDataSyncRelationship(
        id = d.id as String,
        entityAId = d.entityAId as String,
        entityBId = d.entityBId as String,
        className = d.relationshipClass as String,
        classVersion = (d.relationshipClassVersion as Number).toInt(),
        createdAt = d.createdAt as String,
        updatedAt = d.updatedAt as String,
        eTag = d.eTag as String,
        expiresAt = d.expiresAt as String,
        status = d.status as? String,
        payload = payload(op, d),
    )

    @Suppress("UNCHECKED_CAST")
    private fun payload(op: String, d: dynamic): Map<String, Any?>? = fromDataSyncJs(op, d.payload) as? Map<String, Any?>
}
