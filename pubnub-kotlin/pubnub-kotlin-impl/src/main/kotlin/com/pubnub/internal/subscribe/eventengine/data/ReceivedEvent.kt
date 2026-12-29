package com.pubnub.internal.subscribe.eventengine.data

import com.pubnub.api.models.consumer.pubsub.PNEvent
import com.pubnub.internal.managers.DedupKey

/**
 * An event parsed from a subscribe response, not yet delivered to listeners.
 *
 * @property dedupKey null if the event must not be de-duplicated.
 * @property match channel, group or wildcard through which the server sent the event. Used only for logging.
 */
internal data class ReceivedEvent(
    val event: PNEvent,
    val dedupKey: DedupKey?,
    val match: String?,
)
