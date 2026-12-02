package com.pubnub.api.java.endpoints.datasync.user;

import com.pubnub.api.java.endpoints.Endpoint;
import com.pubnub.api.java.models.consumer.datasync.PNDataSyncClassLevel;
import com.pubnub.api.java.models.consumer.datasync.user.PNDataSyncSetUserResult;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * @see com.pubnub.api.java.datasync.DataSync#setUser(String, int)
 */
public interface SetUser extends Endpoint<PNDataSyncSetUserResult> {
    /**
     * Optional user status.
     */
    SetUser status(@Nullable String status);

    /**
     * Optional arbitrary JSON object payload.
     */
    SetUser payload(@Nullable Map<String, Object> payload);

    /**
     * Optional eTag for optimistic concurrency ({@code If-Match} header). A null or blank value means no
     * precondition: the call is a plain upsert and creates the user if it does not exist. Pass {@code "*"} to
     * replace only an existing user (412 if absent), or the stored {@code eTag} to replace only that version
     * (412 if it changed). Pass the eTag exactly as returned by the server. A malformed value gives HTTP 400;
     * a value with characters outside printable ASCII is rejected by the HTTP client before sending, with a
     * {@code PubNubException} and no HTTP status.
     */
    SetUser ifMatch(@Nullable String ifMatch);

    /**
     * Optional entity class identifier. When {@code setUser} creates the user and this is not set, the built-in
     * {@code User} class is used; when set it must be a {@code User} subclass. On replace an optional assertion
     * that must match the stored (concrete) class; a mismatch gives HTTP 400. When not set it is not sent.
     */
    SetUser className(@Nullable String className);

    /**
     * Optional level at which the entity class is defined. When creating it must be {@code GLOBAL} (or unset) for
     * the built-in {@code User} class, otherwise HTTP 400, or equal the subclass's level. On replace it must match
     * the stored level (a mismatch gives HTTP 400). When not set it is not sent.
     */
    SetUser classLevel(@Nullable PNDataSyncClassLevel classLevel);
}
