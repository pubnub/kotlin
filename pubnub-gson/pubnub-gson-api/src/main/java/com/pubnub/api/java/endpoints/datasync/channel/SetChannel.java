package com.pubnub.api.java.endpoints.datasync.channel;

import com.pubnub.api.java.endpoints.Endpoint;
import com.pubnub.api.java.models.consumer.datasync.PNDataSyncClassLevel;
import com.pubnub.api.java.models.consumer.datasync.channel.PNDataSyncSetChannelResult;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * @see com.pubnub.api.java.datasync.DataSync#setChannel(String, int)
 */
public interface SetChannel extends Endpoint<PNDataSyncSetChannelResult> {
    /**
     * Optional channel status.
     */
    SetChannel status(@Nullable String status);

    /**
     * Optional arbitrary JSON object payload.
     */
    SetChannel payload(@Nullable Map<String, Object> payload);

    /**
     * Optional eTag for optimistic concurrency ({@code If-Match} header). A null or blank value means no
     * precondition: the call is a plain upsert and creates the channel if it does not exist. Pass {@code "*"} to
     * replace only an existing channel (412 if absent), or the stored {@code eTag} to replace only that version
     * (412 if it changed). Pass the eTag exactly as returned by the server. A malformed value gives HTTP 400;
     * a value with characters outside printable ASCII is rejected by the HTTP client before sending, with a
     * {@code PubNubException} and no HTTP status.
     */
    SetChannel ifMatch(@Nullable String ifMatch);

    /**
     * Optional entity class identifier. When {@code setChannel} creates the channel and this is not set, the
     * built-in {@code Channel} class is used; when set it must be a {@code Channel} subclass. On replace an
     * optional assertion that must match the stored (concrete) class; a mismatch gives HTTP 400. When not set it
     * is not sent.
     */
    SetChannel className(@Nullable String className);

    /**
     * Optional level at which the entity class is defined. When creating it must be {@code GLOBAL} (or unset) for
     * the built-in {@code Channel} class, otherwise HTTP 400, or equal the subclass's level. On replace it must
     * match the stored level (a mismatch gives HTTP 400). When not set it is not sent.
     */
    SetChannel classLevel(@Nullable PNDataSyncClassLevel classLevel);
}
