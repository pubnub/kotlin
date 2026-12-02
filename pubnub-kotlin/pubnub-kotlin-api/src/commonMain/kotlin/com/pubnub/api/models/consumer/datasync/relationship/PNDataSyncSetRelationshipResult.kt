package com.pubnub.api.models.consumer.datasync.relationship

/**
 * Result of [com.pubnub.api.datasync.DataSync.setRelationship].
 *
 * @property status The HTTP status code of the final attempt: 201 when the relationship was created, 200 when it
 *   was replaced. With a retry configuration that covers DataSync, a create whose response was lost can be
 *   retried and report 200; use `createRelationship` (HTTP 409 on duplicate) when you need exactly-once creation
 *   detection. Likewise, with `ifMatch = eTag` a replace whose response was lost is retried with the now-stale
 *   eTag and fails with 412 even though it was applied; re-read the relationship before treating 412 as a
 *   concurrent change.
 * @property data The stored relationship.
 */
data class PNDataSyncSetRelationshipResult(
    val status: Int,
    val data: PNDataSyncRelationship,
)
