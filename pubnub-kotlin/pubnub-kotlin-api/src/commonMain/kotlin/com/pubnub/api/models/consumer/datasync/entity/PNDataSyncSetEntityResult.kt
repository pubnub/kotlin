package com.pubnub.api.models.consumer.datasync.entity

/**
 * Result of [com.pubnub.api.datasync.DataSync.setEntity].
 *
 * @property status The HTTP status code of the final attempt: 201 when the entity was created, 200 when it was
 *   replaced. With a retry configuration that covers DataSync, a create whose response was lost can be retried
 *   and report 200; use `createEntity` (HTTP 409 on duplicate) when you need exactly-once creation detection.
 *   Likewise, with `ifMatch = eTag` a replace whose response was lost is retried with the now-stale eTag and fails
 *   with 412 even though it was applied; re-read the entity before treating 412 as a concurrent change.
 * @property data The stored entity.
 */
data class PNDataSyncSetEntityResult(
    val status: Int,
    val data: PNDataSyncEntity,
)
