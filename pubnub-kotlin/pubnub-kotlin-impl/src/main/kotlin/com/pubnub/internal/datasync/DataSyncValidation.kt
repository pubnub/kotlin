package com.pubnub.internal.datasync

import com.pubnub.api.PubNubError
import com.pubnub.api.PubNubException
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField

/**
 * Rejects a sort list containing a blank [PNDataSyncSortField.property].
 *
 * Kept client-side because the server silently accepts the mistake: a lone blank property sends no `sort` param and
 * a blank among others sends `sort=name,,x`, whose empty item the server drops. Either way the call succeeds in the
 * wrong order with no error. Other DataSync input sent in the body or query (class names, participant ids) is left
 * to the server, which rejects it with HTTP 400 / DS-0004. Only ids in the URL path are still checked locally.
 */
internal fun List<PNDataSyncSortField>.requireNoBlankSortProperty() {
    if (any { it.property.isBlank() }) {
        throw PubNubException(PubNubError.INVALID_ARGUMENTS, "DataSync sort property must not be blank.")
    }
}
