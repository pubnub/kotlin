package com.pubnub.api.models.consumer.datasync.channel

/**
 * Result of [com.pubnub.api.datasync.DataSync.setChannel].
 *
 * @property status The HTTP status code of the final attempt: 201 when the channel was created, 200 when it was
 *   replaced. With a retry configuration that covers DataSync, a create whose response was lost can be retried
 *   and report 200; use `createChannel` (HTTP 409 on duplicate) when you need exactly-once creation detection.
 *   Likewise, with `ifMatch = eTag` a replace whose response was lost is retried with the now-stale eTag and fails
 *   with 412 even though it was applied; re-read the channel before treating 412 as a concurrent change.
 * @property data The stored channel.
 */
data class PNDataSyncSetChannelResult(
    val status: Int,
    val data: PNDataSyncChannel,
)
