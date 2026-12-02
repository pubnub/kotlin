package com.pubnub.api.java.endpoints.datasync.channel;

import com.pubnub.api.java.endpoints.Endpoint;
import com.pubnub.api.java.models.consumer.datasync.channel.PNDataSyncRemoveChannelResult;
import org.jetbrains.annotations.Nullable;

/**
 * @see com.pubnub.api.java.datasync.DataSync#removeChannel(String)
 */
public interface RemoveChannel extends Endpoint<PNDataSyncRemoveChannelResult> {
    /**
     * Optional eTag for a conditional delete ({@code If-Match} header). A null or blank value means no
     * precondition: the delete is unconditional. Pass the stored {@code eTag} to delete only that version
     * (412 if it changed). Pass the eTag exactly as returned by the server. A malformed value gives HTTP 400;
     * a value with characters outside printable ASCII is rejected by the HTTP client before sending, with a
     * {@code PubNubException} and no HTTP status.
     */
    RemoveChannel ifMatch(@Nullable String ifMatch);
}