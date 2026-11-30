package com.pubnub.api.models.consumer.datasync.user

/**
 * Result of [com.pubnub.api.datasync.DataSync.setUser].
 *
 * @property status The HTTP status code of the final attempt: 201 when the user was created, 200 when it was
 *   replaced. With a retry configuration that covers DataSync, a create whose response was lost can be retried
 *   and report 200; use `createUser` (HTTP 409 on duplicate) when you need exactly-once creation detection.
 *   Likewise, with `ifMatch = eTag` a replace whose response was lost is retried with the now-stale eTag and fails
 *   with 412 even though it was applied; re-read the user before treating 412 as a concurrent change.
 * @property data The stored user.
 */
data class PNDataSyncSetUserResult(
    val status: Int,
    val data: PNDataSyncUser,
)
