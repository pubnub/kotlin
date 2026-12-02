package com.pubnub.api.models.consumer.datasync.membership

/**
 * Result of [com.pubnub.api.datasync.DataSync.setMembership].
 *
 * @property status The HTTP status code of the final attempt: 201 when the membership was created, 200 when it
 *   was replaced. With a retry configuration that covers DataSync, a create whose response was lost can be
 *   retried and report 200; use `createMembership` (HTTP 409 on duplicate) when you need exactly-once creation
 *   detection. Likewise, with `ifMatch = eTag` a replace whose response was lost is retried with the now-stale
 *   eTag and fails with 412 even though it was applied; re-read the membership before treating 412 as a
 *   concurrent change.
 * @property data The stored membership.
 */
data class PNDataSyncSetMembershipResult(
    val status: Int,
    val data: PNDataSyncMembership,
)
