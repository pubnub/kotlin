package com.pubnub.kmp

import com.pubnub.api.models.consumer.datasync.PNDataSyncPage
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncSetEventType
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataSyncAppleMapperTest {
    private val created = 1_700_000_000.0
    private val epochIso = "1970-01-01T00:00:00.000Z"

    private fun fields(updatedAt: Double = created, sideA: String = "", sideB: String = "") = AppleRecordFields(
        id = "id-1",
        className = "Thing",
        classLevel = "SubKey",
        classVersion = 2,
        createdAt = created,
        updatedAt = updatedAt,
        eTag = "e1",
        expiresAt = 0.0,
        status = "active",
        payload = mapOf("k" to "v"),
        sideA = sideA,
        sideB = sideB,
    )

    private fun removed(sideA: String = "", sideB: String = "") =
        AppleRemovedFields("id-9", "Thing", "Global", 3, 0.0, sideA, sideB)

    // ---- D3 = C synthesized status

    @Test
    fun setStatusIsCreatedWhenCreatedAtEqualsUpdatedAt() {
        assertEquals(201, AppleDataSyncStatus.forSet(fields(updatedAt = created)))
    }

    @Test
    fun setStatusIsOkWhenTheRecordWasUpdated() {
        assertEquals(200, AppleDataSyncStatus.forSet(fields(updatedAt = created + 0.001)))
    }

    @Test
    fun createAndOtherStatuses() {
        assertEquals(201, AppleDataSyncStatus.CREATED)
        assertEquals(200, AppleDataSyncStatus.OK)
    }

    // ---- records and page

    @Test
    fun timestampsAreIsoUtcWithMillis() {
        assertEquals(epochIso, appleIsoTimestamp(0.0))
        assertEquals("2023-11-14T22:13:20.250Z", appleIsoTimestamp(created + 0.25))
    }

    @Test
    fun entityRecordMapsAllFields() {
        val entity = fields().toPNDataSyncEntity()
        assertEquals("id-1", entity.id)
        assertEquals("Thing", entity.className)
        assertEquals(2, entity.classVersion)
        assertEquals("SubKey", entity.classLevel)
        assertEquals(appleIsoTimestamp(created), entity.createdAt)
        assertEquals(epochIso, entity.expiresAt)
        assertEquals("e1", entity.eTag)
        assertEquals("active", entity.status)
        assertEquals(mapOf("k" to "v"), entity.payload)
    }

    @Test
    fun membershipAndRelationshipSides() {
        val membership = fields(sideA = "ch", sideB = "us").toPNDataSyncMembership()
        assertEquals("ch", membership.channelId)
        assertEquals("us", membership.userId)
        val relationship = fields(sideA = "a", sideB = "b").toPNDataSyncRelationship()
        assertEquals("a", relationship.entityAId)
        assertEquals("b", relationship.entityBId)
    }

    @Test
    fun pageMapping() {
        assertEquals(PNDataSyncPage(cursor = "c", hasNext = true, limit = 10), applePage("c", true, 10, present = true))
        assertEquals(PNDataSyncPage(), applePage("c", true, 10, present = false))
    }

    // ---- events

    @Test
    fun entitySetEventsByKind() {
        val user = assertIs<PNSetDataSyncUserEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.EntitySet(true, "user", fields()))
        )
        assertEquals(PNDataSyncSetEventType.CREATE, user.event)
        assertEquals("user", user.type)
        assertEquals("data-sync", user.source)
        assertEquals("", user.version)
        assertEquals("SubKey", user.classLevel)
        assertEquals("id-1", user.data.id)

        val channel = assertIs<PNSetDataSyncChannelEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.EntitySet(false, "channel", fields()))
        )
        assertEquals(PNDataSyncSetEventType.UPDATE, channel.event)
        assertEquals("channel", channel.type)

        val entity = assertIs<PNSetDataSyncEntityEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.EntitySet(true, "custom", fields()))
        )
        assertEquals("entity", entity.type)
        assertEquals(mapOf("k" to "v"), entity.data.payload)
    }

    @Test
    fun entityDeleteEventsByKind() {
        val user = assertIs<PNDeleteDataSyncUserEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.EntityDeleted("user", removed()))
        )
        assertEquals("id-9", user.id)
        assertEquals(epochIso, user.deletedAt)
        assertEquals("Global", user.classLevel)
        assertIs<PNDeleteDataSyncChannelEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.EntityDeleted("channel", removed()))
        )
        assertEquals(
            "entity",
            assertIs<PNDeleteDataSyncEntityEventMessage>(
                appleDataSyncEventMessage(AppleDataSyncChange.EntityDeleted("custom", removed()))
            ).type
        )
    }

    @Test
    fun relationshipSetEventsHaveNullClassLevel() {
        val membership = assertIs<PNSetDataSyncMembershipEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.RelationshipSet(true, "membership", fields(sideA = "ch", sideB = "us")))
        )
        assertEquals("membership", membership.type)
        assertNull(membership.classLevel)
        assertEquals("ch", membership.data.channelId)
        assertEquals("us", membership.data.userId)

        val relationship = assertIs<PNSetDataSyncRelationshipEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.RelationshipSet(false, "custom", fields(sideA = "a", sideB = "b")))
        )
        assertEquals("relationship", relationship.type)
        assertEquals(PNDataSyncSetEventType.UPDATE, relationship.event)
        assertEquals("a", relationship.data.entityAId)
    }

    @Test
    fun relationshipDeleteEventsKeepClassLevelAndSides() {
        val membership = assertIs<PNDeleteDataSyncMembershipEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.RelationshipDeleted("membership", removed("ch", "us")))
        )
        assertEquals("ch", membership.channelId)
        assertEquals("us", membership.userId)
        assertEquals("Global", membership.classLevel)

        val relationship = assertIs<PNDeleteDataSyncRelationshipEventMessage>(
            appleDataSyncEventMessage(AppleDataSyncChange.RelationshipDeleted("custom", removed("a", "b")))
        )
        assertEquals("a", relationship.entityAId)
        assertEquals("b", relationship.entityBId)
    }

    @Test
    fun unknownEventPassesThrough() {
        val unknown = assertIs<PNUnknownDataSyncEventMessage>(
            appleDataSyncEventMessage(
                AppleDataSyncChange.Unknown("widget", "spin", "W", null, 4, mapOf("m" to 1L), mapOf("p" to true))
            )
        )
        assertEquals("widget", unknown.type)
        assertEquals("spin", unknown.event)
        assertEquals(4, unknown.classVersion)
        assertEquals(mapOf("m" to 1L), unknown.metadata)
        assertEquals(mapOf("p" to true), unknown.data)
    }

    @Test
    fun dropLogReportsEachKeyOnce() {
        val log = DataSyncDropLog()
        assertTrue(log.firstTime("user/create"))
        assertFalse(log.firstTime("user/create"))
        assertTrue(log.firstTime("user/delete"))
    }

    @OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
    @Test
    fun nullSwiftEventIsDropped() {
        assertNull(createDataSyncEvent(null, DataSyncDropLog()))
    }
}
