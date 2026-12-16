package com.pubnub.kmp

import com.pubnub.api.models.consumer.pubsub.BasePubSubResult
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncChannelData
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncEntityData
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncEventResult
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncMembershipData
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncRelationshipData
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncSetEventType
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncUserData
import com.pubnub.api.models.consumer.pubsub.datasync.PNDeleteDataSyncChannelEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNDeleteDataSyncEntityEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNDeleteDataSyncMembershipEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNDeleteDataSyncRelationshipEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNDeleteDataSyncUserEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNSetDataSyncChannelEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNSetDataSyncEntityEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNSetDataSyncMembershipEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNSetDataSyncRelationshipEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNSetDataSyncUserEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNUnknownDataSyncEventMessage
import PubNub as PubNubJs

private const val SOURCE_DATA_SYNC = "data-sync"

/**
 * Maps a JS SDK DataSync (`e=5`) event onto the Kotlin sealed leaves.
 *
 * Dispatch is on the wire `(event, type)` pair — the same key the JVM deserializer uses — rather than on
 * the JS-derived `objectType`, so both targets pick the same leaf for the same wire message. Unrecognized
 * pairs map to [PNUnknownDataSyncEventMessage] instead of throwing.
 */
internal fun PubNubJs.DataSyncEvent.toDataSyncEventResult(): PNDataSyncEventResult {
    return PNDataSyncEventResult(
        BasePubSubResult(
            channel,
            subscription,
            timetoken.toLong(),
            null,
            null
        ),
        message.toDataSyncEventMessage()
    )
}

/**
 * [toDataSyncEventResult] that never throws into npm's event dispatch: a malformed event is dropped (`null`) and
 * `console.warn("DataSync event dropped: type=<t> event=<e>: <message>")` is logged once per `(type, event)` key.
 * [dropped] holds the keys already logged; it belongs to one listener / subscription and is only touched on the JS
 * thread.
 */
internal fun PubNubJs.DataSyncEvent.safeDataSync(dropped: MutableSet<String>): PNDataSyncEventResult? =
    try {
        toDataSyncEventResult()
    } catch (e: Throwable) {
        val message: dynamic = this.asDynamic()?.message
        val type = (message?.type as? String) ?: "?"
        val event = (message?.event as? String) ?: "?"
        if (dropped.add("$type/$event")) {
            console.warn("DataSync event dropped: type=$type event=$event: ${e.message}")
        }
        null
    }

/** npm's `onDataSync` handler for one listener: converts with [safeDataSync] and passes every kept event to [deliver]. */
internal fun dataSyncEventHandler(deliver: (PNDataSyncEventResult) -> Unit): (PubNubJs.DataSyncEvent) -> Unit {
    val dropped = mutableSetOf<String>()
    return { event -> event.safeDataSync(dropped)?.let(deliver) }
}

private fun PubNubJs.DataSyncMessage.toDataSyncEventMessage(): PNDataSyncEventMessage {
    val source = source.unsafeCast<String?>() ?: SOURCE_DATA_SYNC
    val classVersion = classVersion?.toInt()
    val setEvent = when (event) {
        "create" -> PNDataSyncSetEventType.CREATE
        "update" -> PNDataSyncSetEventType.UPDATE
        else -> null
    }
    val raw: dynamic = data
    return when {
        setEvent != null && type == "user" -> PNSetDataSyncUserEventMessage(
            source,
            version,
            setEvent,
            type,
            className,
            classLevel,
            classVersion,
            PNDataSyncUserData(
                raw.id,
                raw.createdAt,
                raw.updatedAt,
                raw.eTag,
                raw.expiresAt,
                raw.status.unsafeCast<String?>(),
                payloadOf(raw)
            )
        )
        setEvent != null && type == "channel" -> PNSetDataSyncChannelEventMessage(
            source,
            version,
            setEvent,
            type,
            className,
            classLevel,
            classVersion,
            PNDataSyncChannelData(
                raw.id,
                raw.createdAt,
                raw.updatedAt,
                raw.eTag,
                raw.expiresAt,
                raw.status.unsafeCast<String?>(),
                payloadOf(raw)
            )
        )
        setEvent != null && type == "entity" -> PNSetDataSyncEntityEventMessage(
            source,
            version,
            setEvent,
            type,
            className,
            classLevel,
            classVersion,
            PNDataSyncEntityData(
                raw.id,
                raw.createdAt,
                raw.updatedAt,
                raw.eTag,
                raw.expiresAt,
                raw.status.unsafeCast<String?>(),
                payloadOf(raw)
            )
        )
        setEvent != null && type == "membership" -> PNSetDataSyncMembershipEventMessage(
            source,
            version,
            setEvent,
            type,
            className,
            classLevel,
            classVersion,
            PNDataSyncMembershipData(
                raw.id, raw.channelId.unsafeCast<String?>().orEmpty(), raw.userId.unsafeCast<String?>().orEmpty(),
                raw.createdAt, raw.updatedAt, raw.eTag, raw.expiresAt, raw.status.unsafeCast<String?>(), payloadOf(raw)
            )
        )
        setEvent != null && type == "relationship" -> PNSetDataSyncRelationshipEventMessage(
            source,
            version,
            setEvent,
            type,
            className,
            classLevel,
            classVersion,
            PNDataSyncRelationshipData(
                raw.id, raw.entityAId.unsafeCast<String?>().orEmpty(), raw.entityBId.unsafeCast<String?>().orEmpty(),
                raw.createdAt, raw.updatedAt, raw.eTag, raw.expiresAt, raw.status.unsafeCast<String?>(), payloadOf(raw)
            )
        )
        event == "delete" && type == "user" -> PNDeleteDataSyncUserEventMessage(
            source,
            version,
            type,
            className,
            classLevel,
            classVersion,
            raw.id,
            raw.deletedAt
        )
        event == "delete" && type == "channel" -> PNDeleteDataSyncChannelEventMessage(
            source,
            version,
            type,
            className,
            classLevel,
            classVersion,
            raw.id,
            raw.deletedAt
        )
        event == "delete" && type == "entity" -> PNDeleteDataSyncEntityEventMessage(
            source,
            version,
            type,
            className,
            classLevel,
            classVersion,
            raw.id,
            raw.deletedAt
        )
        // `as? String` compiles to a `typeof === 'string'` check: absent/null/non-string ids -> "" (JVM parity).
        event == "delete" && type == "membership" -> PNDeleteDataSyncMembershipEventMessage(
            source,
            version,
            type,
            className,
            classLevel,
            classVersion,
            raw.id,
            raw.deletedAt,
            (raw.channelId as? String).orEmpty(),
            (raw.userId as? String).orEmpty()
        )
        event == "delete" && type == "relationship" -> PNDeleteDataSyncRelationshipEventMessage(
            source,
            version,
            type,
            className,
            classLevel,
            classVersion,
            raw.id,
            raw.deletedAt,
            (raw.entityAId as? String).orEmpty(),
            (raw.entityBId as? String).orEmpty()
        )
        else -> PNUnknownDataSyncEventMessage(
            source, version, event, type, className, classLevel, classVersion,
            buildMap {
                put("source", source)
                put("event", event)
                put("type", type)
                className?.let { put("className", it) }
                classLevel?.let { put("classLevel", it) }
                classVersion?.let { put("classVersion", it) }
            },
            @Suppress("UNCHECKED_CAST")
            (fromDataSyncJs(EVENT_OP, data) as? Map<String, Any?>)
        )
    }
}

private const val EVENT_OP = "event"

// Deep conversion (nested objects -> Map, arrays -> List), the same rules as the REST results.
@Suppress("UNCHECKED_CAST")
private fun payloadOf(raw: dynamic): Map<String, Any?>? = fromDataSyncJs(EVENT_OP, raw.payload) as? Map<String, Any?>
