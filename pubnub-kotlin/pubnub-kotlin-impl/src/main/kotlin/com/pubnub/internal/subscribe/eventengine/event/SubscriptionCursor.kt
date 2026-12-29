package com.pubnub.internal.subscribe.eventengine.event

/**
 * @property requestedByApp true if the app supplied the timetoken in `subscribe` or `reconnect`. Such a cursor asks for
 * a replay, so receiving from it clears the de-duplication history. Must survive until the receive request is made.
 */
internal data class SubscriptionCursor(
    val timetoken: Long,
    val region: String?,
    val requestedByApp: Boolean = false,
)
