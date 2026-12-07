package com.pubnub.kmp

import cocoapods.PubNubSwift.KMPAnyJSON
import cocoapods.PubNubSwift.KMPDataSyncChannel
import cocoapods.PubNubSwift.KMPDataSyncEntity
import cocoapods.PubNubSwift.KMPDataSyncEntityCreatedResult
import cocoapods.PubNubSwift.KMPDataSyncEntityDeletedResult
import cocoapods.PubNubSwift.KMPDataSyncEntityUpdatedResult
import cocoapods.PubNubSwift.KMPDataSyncEvent
import cocoapods.PubNubSwift.KMPDataSyncMembership
import cocoapods.PubNubSwift.KMPDataSyncPage
import cocoapods.PubNubSwift.KMPDataSyncRelationship
import cocoapods.PubNubSwift.KMPDataSyncRelationshipCreatedResult
import cocoapods.PubNubSwift.KMPDataSyncRelationshipDeletedResult
import cocoapods.PubNubSwift.KMPDataSyncRelationshipUpdatedResult
import cocoapods.PubNubSwift.KMPDataSyncRemovedEntity
import cocoapods.PubNubSwift.KMPDataSyncRemovedRelationship
import cocoapods.PubNubSwift.KMPDataSyncUnknownResult
import cocoapods.PubNubSwift.KMPDataSyncUser
import cocoapods.PubNubSwift.KMPPubNub
import com.pubnub.api.models.consumer.datasync.PNDataSyncPage
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncChannel
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncEntity
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncMembership
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncRelationship
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncUser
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
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSLog
import platform.Foundation.NSSelectorFromString
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneWithName
import kotlin.concurrent.AtomicReference

// ---------------------------------------------------------------------------------------------------------------
// Pure model: what the Apple layer reads from a Swift DataSync object. Times are seconds since 1970 (NSDate), so the
// D3 status inference can compare them before they are rendered to strings.
// ---------------------------------------------------------------------------------------------------------------

internal data class AppleRecordFields(
    val id: String,
    val className: String,
    val classLevel: String?,
    val classVersion: Int,
    val createdAt: Double,
    val updatedAt: Double,
    val eTag: String,
    val expiresAt: Double,
    val status: String?,
    val payload: Map<String, Any?>?,
    /** Membership `channelId` / relationship `entityAId`. */
    val sideA: String = "",
    /** Membership `userId` / relationship `entityBId`. */
    val sideB: String = "",
)

internal data class AppleRemovedFields(
    val id: String,
    val className: String,
    val classLevel: String?,
    val classVersion: Int,
    val deletedAt: Double,
    val sideA: String = "",
    val sideB: String = "",
)

/** A DataSync realtime event as read from Swift, before it is mapped onto the Kotlin sealed leaves. */
internal sealed class AppleDataSyncChange {
    data class EntitySet(val created: Boolean, val kind: String, val entity: AppleRecordFields) : AppleDataSyncChange()

    data class EntityDeleted(val kind: String, val removed: AppleRemovedFields) : AppleDataSyncChange()

    data class RelationshipSet(val created: Boolean, val kind: String, val relationship: AppleRecordFields) :
        AppleDataSyncChange()

    data class RelationshipDeleted(val kind: String, val removed: AppleRemovedFields) : AppleDataSyncChange()

    data class Unknown(
        val type: String,
        val event: String,
        val className: String?,
        val classLevel: String?,
        val classVersion: Int?,
        val metadata: Map<String, Any?>?,
        val payload: Map<String, Any?>?,
    ) : AppleDataSyncChange()
}

// ---------------------------------------------------------------------------------------------------------------
// Pure mappers
// ---------------------------------------------------------------------------------------------------------------

/** Apple's DataSync status (D3 = C): Swift does not expose the HTTP status. */
internal object AppleDataSyncStatus {
    const val CREATED = 201
    const val OK = 200

    /** `set*`: 201 when the record was just created (the server writes one instant to both columns), else 200. */
    fun forSet(fields: AppleRecordFields): Int =
        if (fields.createdAt == fields.updatedAt) {
            CREATED
        } else {
            OK
        }
}

private val isoFormatter: NSDateFormatter by lazy {
    NSDateFormatter().apply {
        dateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
        locale = NSLocale(localeIdentifier = "en_US_POSIX")
        timeZone = requireNotNull(NSTimeZone.timeZoneWithName("UTC"))
    }
}

/** ISO-8601 UTC with milliseconds. Apple re-renders the server timestamp from `Date` (S6). */
internal fun appleIsoTimestamp(secondsSince1970: Double): String =
    isoFormatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(secondsSince1970))

internal fun AppleRecordFields.toPNDataSyncEntity() = PNDataSyncEntity(
    id = id,
    className = className,
    classVersion = classVersion,
    classLevel = classLevel,
    createdAt = appleIsoTimestamp(createdAt),
    updatedAt = appleIsoTimestamp(updatedAt),
    eTag = eTag,
    expiresAt = appleIsoTimestamp(expiresAt),
    status = status,
    payload = payload,
)

internal fun AppleRecordFields.toPNDataSyncUser() = PNDataSyncUser(
    id = id,
    className = className,
    classVersion = classVersion,
    classLevel = classLevel,
    createdAt = appleIsoTimestamp(createdAt),
    updatedAt = appleIsoTimestamp(updatedAt),
    eTag = eTag,
    expiresAt = appleIsoTimestamp(expiresAt),
    status = status,
    payload = payload,
)

internal fun AppleRecordFields.toPNDataSyncChannel() = PNDataSyncChannel(
    id = id,
    className = className,
    classVersion = classVersion,
    classLevel = classLevel,
    createdAt = appleIsoTimestamp(createdAt),
    updatedAt = appleIsoTimestamp(updatedAt),
    eTag = eTag,
    expiresAt = appleIsoTimestamp(expiresAt),
    status = status,
    payload = payload,
)

internal fun AppleRecordFields.toPNDataSyncMembership() = PNDataSyncMembership(
    id = id,
    channelId = sideA,
    userId = sideB,
    className = className,
    classVersion = classVersion,
    createdAt = appleIsoTimestamp(createdAt),
    updatedAt = appleIsoTimestamp(updatedAt),
    eTag = eTag,
    expiresAt = appleIsoTimestamp(expiresAt),
    status = status,
    payload = payload,
)

internal fun AppleRecordFields.toPNDataSyncRelationship() = PNDataSyncRelationship(
    id = id,
    entityAId = sideA,
    entityBId = sideB,
    className = className,
    classVersion = classVersion,
    createdAt = appleIsoTimestamp(createdAt),
    updatedAt = appleIsoTimestamp(updatedAt),
    eTag = eTag,
    expiresAt = appleIsoTimestamp(expiresAt),
    status = status,
    payload = payload,
)

internal fun applePage(cursor: String?, hasNext: Boolean, limit: Int?, present: Boolean): PNDataSyncPage =
    if (present) {
        PNDataSyncPage(cursor = cursor, hasNext = hasNext, limit = limit)
    } else {
        PNDataSyncPage()
    }

/** Apple has no envelope `source`/`version` (S6): sentinels. */
internal const val APPLE_DATA_SYNC_SOURCE = "data-sync"
internal const val APPLE_DATA_SYNC_VERSION = ""

private fun AppleRecordFields.toUserData() =
    PNDataSyncUserData(
        id = id,
        createdAt = appleIsoTimestamp(createdAt),
        updatedAt = appleIsoTimestamp(updatedAt),
        eTag = eTag,
        expiresAt = appleIsoTimestamp(expiresAt),
        status = status,
        payload = payload,
    )

private fun AppleRecordFields.toChannelData() =
    PNDataSyncChannelData(
        id = id,
        createdAt = appleIsoTimestamp(createdAt),
        updatedAt = appleIsoTimestamp(updatedAt),
        eTag = eTag,
        expiresAt = appleIsoTimestamp(expiresAt),
        status = status,
        payload = payload,
    )

private fun AppleRecordFields.toEntityData() =
    PNDataSyncEntityData(
        id = id,
        createdAt = appleIsoTimestamp(createdAt),
        updatedAt = appleIsoTimestamp(updatedAt),
        eTag = eTag,
        expiresAt = appleIsoTimestamp(expiresAt),
        status = status,
        payload = payload,
    )

private fun AppleRecordFields.toMembershipData() =
    PNDataSyncMembershipData(
        id = id,
        channelId = sideA,
        userId = sideB,
        createdAt = appleIsoTimestamp(createdAt),
        updatedAt = appleIsoTimestamp(updatedAt),
        eTag = eTag,
        expiresAt = appleIsoTimestamp(expiresAt),
        status = status,
        payload = payload,
    )

private fun AppleRecordFields.toRelationshipData() =
    PNDataSyncRelationshipData(
        id = id,
        entityAId = sideA,
        entityBId = sideB,
        createdAt = appleIsoTimestamp(createdAt),
        updatedAt = appleIsoTimestamp(updatedAt),
        eTag = eTag,
        expiresAt = appleIsoTimestamp(expiresAt),
        status = status,
        payload = payload,
    )

/** Maps an Apple DataSync change onto the Kotlin sealed leaves (the same `(event, type)` keys as JVM / JS). */
internal fun appleDataSyncEventMessage(change: AppleDataSyncChange): PNDataSyncEventMessage {
    val source = APPLE_DATA_SYNC_SOURCE
    val version = APPLE_DATA_SYNC_VERSION
    return when (change) {
        is AppleDataSyncChange.EntitySet -> {
            val event = if (change.created) {
                PNDataSyncSetEventType.CREATE
            } else {
                PNDataSyncSetEventType.UPDATE
            }
            val e = change.entity
            when (change.kind) {
                "user" -> PNSetDataSyncUserEventMessage(
                    source = source,
                    version = version,
                    event = event,
                    type = "user",
                    className = e.className,
                    classLevel = e.classLevel,
                    classVersion = e.classVersion,
                    data = e.toUserData(),
                )
                "channel" -> PNSetDataSyncChannelEventMessage(
                    source = source,
                    version = version,
                    event = event,
                    type = "channel",
                    className = e.className,
                    classLevel = e.classLevel,
                    classVersion = e.classVersion,
                    data = e.toChannelData(),
                )
                else -> PNSetDataSyncEntityEventMessage(
                    source = source,
                    version = version,
                    event = event,
                    type = "entity",
                    className = e.className,
                    classLevel = e.classLevel,
                    classVersion = e.classVersion,
                    data = e.toEntityData(),
                )
            }
        }
        is AppleDataSyncChange.EntityDeleted -> {
            val r = change.removed
            val deletedAt = appleIsoTimestamp(r.deletedAt)
            when (change.kind) {
                "user" -> PNDeleteDataSyncUserEventMessage(
                    source = source,
                    version = version,
                    type = "user",
                    className = r.className,
                    classLevel = r.classLevel,
                    classVersion = r.classVersion,
                    id = r.id,
                    deletedAt = deletedAt,
                )
                "channel" -> PNDeleteDataSyncChannelEventMessage(
                    source = source,
                    version = version,
                    type = "channel",
                    className = r.className,
                    classLevel = r.classLevel,
                    classVersion = r.classVersion,
                    id = r.id,
                    deletedAt = deletedAt,
                )
                else -> PNDeleteDataSyncEntityEventMessage(
                    source = source,
                    version = version,
                    type = "entity",
                    className = r.className,
                    classLevel = r.classLevel,
                    classVersion = r.classVersion,
                    id = r.id,
                    deletedAt = deletedAt,
                )
            }
        }
        is AppleDataSyncChange.RelationshipSet -> {
            val event = if (change.created) {
                PNDataSyncSetEventType.CREATE
            } else {
                PNDataSyncSetEventType.UPDATE
            }
            val r = change.relationship
            // Swift does not expose a relationship classLevel on set events (S6): null.
            when (change.kind) {
                "membership" -> PNSetDataSyncMembershipEventMessage(
                    source = source,
                    version = version,
                    event = event,
                    type = "membership",
                    className = r.className,
                    classLevel = null,
                    classVersion = r.classVersion,
                    data = r.toMembershipData(),
                )
                else -> PNSetDataSyncRelationshipEventMessage(
                    source = source,
                    version = version,
                    event = event,
                    type = "relationship",
                    className = r.className,
                    classLevel = null,
                    classVersion = r.classVersion,
                    data = r.toRelationshipData(),
                )
            }
        }
        is AppleDataSyncChange.RelationshipDeleted -> {
            val r = change.removed
            val deletedAt = appleIsoTimestamp(r.deletedAt)
            when (change.kind) {
                "membership" -> PNDeleteDataSyncMembershipEventMessage(
                    source = source,
                    version = version,
                    type = "membership",
                    className = r.className,
                    classLevel = r.classLevel,
                    classVersion = r.classVersion,
                    id = r.id,
                    deletedAt = deletedAt,
                    channelId = r.sideA,
                    userId = r.sideB,
                )
                else -> PNDeleteDataSyncRelationshipEventMessage(
                    source = source,
                    version = version,
                    type = "relationship",
                    className = r.className,
                    classLevel = r.classLevel,
                    classVersion = r.classVersion,
                    id = r.id,
                    deletedAt = deletedAt,
                    entityAId = r.sideA,
                    entityBId = r.sideB,
                )
            }
        }
        is AppleDataSyncChange.Unknown -> PNUnknownDataSyncEventMessage(
            source = source,
            version = version,
            event = change.event,
            type = change.type,
            className = change.className,
            classLevel = change.classLevel,
            classVersion = change.classVersion,
            metadata = change.metadata,
            data = change.payload,
        )
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Thin ObjC adapters
// ---------------------------------------------------------------------------------------------------------------

@OptIn(ExperimentalForeignApi::class)
@Suppress("UNCHECKED_CAST")
internal fun appleJsonObject(json: KMPAnyJSON?): Map<String, Any?>? =
    json?.asMap()?.let { fromAppleJson(it) as Map<String, Any?> }

@OptIn(ExperimentalForeignApi::class)
internal fun KMPDataSyncEntity.toFields() =
    AppleRecordFields(
        id = id(),
        className = entityClass(),
        classLevel = classLevel(),
        classVersion = classVersion().toInt(),
        createdAt = createdAt().timeIntervalSince1970,
        updatedAt = updatedAt().timeIntervalSince1970,
        eTag = eTag(),
        expiresAt = expiresAt().timeIntervalSince1970,
        status = status(),
        payload = appleJsonObject(payload()),
    )

@OptIn(ExperimentalForeignApi::class)
internal fun KMPDataSyncUser.toFields() =
    AppleRecordFields(
        id = id(),
        className = entityClass(),
        classLevel = classLevel(),
        classVersion = classVersion().toInt(),
        createdAt = createdAt().timeIntervalSince1970,
        updatedAt = updatedAt().timeIntervalSince1970,
        eTag = eTag(),
        expiresAt = expiresAt().timeIntervalSince1970,
        status = status(),
        payload = appleJsonObject(payload()),
    )

@OptIn(ExperimentalForeignApi::class)
internal fun KMPDataSyncChannel.toFields() =
    AppleRecordFields(
        id = id(),
        className = entityClass(),
        classLevel = classLevel(),
        classVersion = classVersion().toInt(),
        createdAt = createdAt().timeIntervalSince1970,
        updatedAt = updatedAt().timeIntervalSince1970,
        eTag = eTag(),
        expiresAt = expiresAt().timeIntervalSince1970,
        status = status(),
        payload = appleJsonObject(payload()),
    )

@OptIn(ExperimentalForeignApi::class)
internal fun KMPDataSyncMembership.toFields() =
    AppleRecordFields(
        id = id(),
        className = relationshipClass(),
        classLevel = null,
        classVersion = classVersion().toInt(),
        createdAt = createdAt().timeIntervalSince1970,
        updatedAt = updatedAt().timeIntervalSince1970,
        eTag = eTag(),
        expiresAt = expiresAt().timeIntervalSince1970,
        status = status(),
        payload = appleJsonObject(payload()),
        sideA = channelId(),
        sideB = userId(),
    )

@OptIn(ExperimentalForeignApi::class)
internal fun KMPDataSyncRelationship.toFields() =
    AppleRecordFields(
        id = id(),
        className = relationshipClass(),
        classLevel = null,
        classVersion = classVersion().toInt(),
        createdAt = createdAt().timeIntervalSince1970,
        updatedAt = updatedAt().timeIntervalSince1970,
        eTag = eTag(),
        expiresAt = expiresAt().timeIntervalSince1970,
        status = status(),
        payload = appleJsonObject(payload()),
        sideA = entityAId(),
        sideB = entityBId(),
    )

@OptIn(ExperimentalForeignApi::class)
internal fun KMPDataSyncPage?.toPNDataSyncPage(): PNDataSyncPage =
    applePage(
        cursor = this?.cursor(),
        hasNext = this?.hasNext() ?: false,
        limit = this?.limit()?.toInt(),
        present = this != null,
    )

@OptIn(ExperimentalForeignApi::class)
private fun KMPDataSyncRemovedEntity.toFields() =
    AppleRemovedFields(
        id = id(),
        className = objectClass(),
        classLevel = classLevel(),
        classVersion = classVersion().toInt(),
        deletedAt = deletedAt().timeIntervalSince1970,
    )

@OptIn(ExperimentalForeignApi::class)
private fun KMPDataSyncRemovedRelationship.toFields(): AppleRemovedFields {
    val withIds = AppleDataSyncCapabilities.removedRelationshipIds
    return AppleRemovedFields(
        id = id(),
        className = objectClass(),
        classLevel = classLevel(),
        classVersion = classVersion().toInt(),
        deletedAt = deletedAt().timeIntervalSince1970,
        sideA = if (withIds) {
            entityAId()
        } else {
            ""
        },
        sideB = if (withIds) {
            entityBId()
        } else {
            ""
        },
    )
}

@OptIn(ExperimentalForeignApi::class)
internal fun KMPDataSyncEvent.toAppleDataSyncChange(): AppleDataSyncChange =
    when (this) {
        is KMPDataSyncEntityCreatedResult -> AppleDataSyncChange.EntitySet(true, kind(), entity().toFields())
        is KMPDataSyncEntityUpdatedResult -> AppleDataSyncChange.EntitySet(false, kind(), entity().toFields())
        is KMPDataSyncEntityDeletedResult -> AppleDataSyncChange.EntityDeleted(kind(), removedEntity().toFields())
        is KMPDataSyncRelationshipCreatedResult ->
            AppleDataSyncChange.RelationshipSet(true, kind(), relationship().toFields())
        is KMPDataSyncRelationshipUpdatedResult ->
            AppleDataSyncChange.RelationshipSet(false, kind(), relationship().toFields())
        is KMPDataSyncRelationshipDeletedResult ->
            AppleDataSyncChange.RelationshipDeleted(kind(), removedRelationship().toFields())
        is KMPDataSyncUnknownResult -> AppleDataSyncChange.Unknown(
            type = type(),
            event = event(),
            className = objectClass(),
            classLevel = classLevel(),
            classVersion = classVersion()?.intValue,
            metadata = appleJsonObject(metadata()),
            payload = appleJsonObject(payload()),
        )
        else -> throw IllegalArgumentException("unrecognized ${this::class.simpleName}")
    }

/**
 * Logs a dropped DataSync event once per `(type, event)` key (T2-9). One instance per listener / subscription.
 * Copy-on-write set: written only on drops, callbacks may arrive on Swift's queue.
 */
internal class DataSyncDropLog {
    private val seen = AtomicReference<Set<String>>(emptySet())

    /** Returns `true` the first time [key] is seen (the caller then logs). */
    fun firstTime(key: String): Boolean {
        while (true) {
            val current = seen.value
            if (key in current) {
                return false
            }
            if (seen.compareAndSet(current, current + key)) {
                return true
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun KMPDataSyncEvent.dropKey(): String =
    when (this) {
        is KMPDataSyncEntityCreatedResult -> "${kind()}/create"
        is KMPDataSyncEntityUpdatedResult -> "${kind()}/update"
        is KMPDataSyncEntityDeletedResult -> "${kind()}/delete"
        is KMPDataSyncRelationshipCreatedResult -> "${kind()}/create"
        is KMPDataSyncRelationshipUpdatedResult -> "${kind()}/update"
        is KMPDataSyncRelationshipDeletedResult -> "${kind()}/delete"
        is KMPDataSyncUnknownResult -> "${type()}/${event()}"
        else -> "?"
    }

/** Maps a Swift DataSync event; a malformed one is dropped (null) and logged once per `(type, event)`. */
@OptIn(ExperimentalForeignApi::class)
internal fun createDataSyncEvent(from: KMPDataSyncEvent?, dropLog: DataSyncDropLog): PNDataSyncEventResult? {
    if (from == null) {
        return null
    }
    return try {
        PNDataSyncEventResult(
            BasePubSubResult(
                channel = from.channel(),
                subscription = from.subscription(),
                timetoken = from.timetoken().toLong(),
                userMetadata = null,
                publisher = null,
            ),
            appleDataSyncEventMessage(from.toAppleDataSyncChange())
        )
    } catch (e: Exception) {
        val key = runCatching { from.dropKey() }.getOrDefault("?")
        if (dropLog.firstTime(key)) {
            NSLog("%@", "DataSync event dropped: key=$key: ${e.message}")
        }
        null
    }
}

/**
 * Selector probe (T1-6, T2-10): does the linked PubNubSwift expose the 11.2.0 DataSync selectors? A pod without them
 * fails `set*` with a [PubNubException]-wrapped [UnsupportedOperationException] instead of crashing, and delete
 * relationship/membership leaves use `""` for the participant ids.
 */
@OptIn(ExperimentalForeignApi::class)
internal object AppleDataSyncCapabilities {
    private val SET_SELECTORS = listOf(
        "setDataSyncEntityWithId:classVersion:className:classLevel:status:payload:ifMatchesEtag:onSuccess:onFailure:",
        "setDataSyncUserWithId:classVersion:className:classLevel:status:payload:ifMatchesEtag:onSuccess:onFailure:",
        "setDataSyncChannelWithId:classVersion:className:classLevel:status:payload:ifMatchesEtag:onSuccess:onFailure:",
        "setDataSyncMembershipWithId:classVersion:channelId:userId:status:payload:ifMatchesEtag:onSuccess:onFailure:",
        "setDataSyncRelationshipWithId:classVersion:className:entityAId:entityBId:status:payload:ifMatchesEtag:" +
            "onSuccess:onFailure:",
    )

    val setOperations: Boolean by lazy {
        SET_SELECTORS.all { KMPPubNub.instancesRespondToSelector(NSSelectorFromString(it)) }
    }

    val removedRelationshipIds: Boolean by lazy {
        KMPDataSyncRemovedRelationship.instancesRespondToSelector(NSSelectorFromString("entityAId")) &&
            KMPDataSyncRemovedRelationship.instancesRespondToSelector(NSSelectorFromString("entityBId"))
    }

    fun missingSetOperations(op: String) =
        UnsupportedOperationException(
            "DataSync $op: this release requires the PubNubSwift 11.2.0 DataSync selectors, which the linked " +
                "PubNubSwift does not expose"
        )
}
