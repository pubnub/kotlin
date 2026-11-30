package com.pubnub.api.java.endpoints.datasync.membership;

import com.pubnub.api.java.endpoints.Endpoint;
import com.pubnub.api.java.models.consumer.datasync.membership.PNDataSyncSetMembershipResult;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * @see com.pubnub.api.java.datasync.DataSync#setMembership(String, int)
 */
public interface SetMembership extends Endpoint<PNDataSyncSetMembershipResult> {
    /**
     * Optional status to store with the membership. Because {@code setMembership} replaces the membership in
     * full, leaving this unset clears any previously stored status rather than preserving it.
     */
    SetMembership status(@Nullable String status);

    /**
     * Optional replacement payload (arbitrary JSON object). Because {@code setMembership} replaces the
     * membership in full, leaving this unset clears any previously stored payload rather than preserving it.
     */
    SetMembership payload(@Nullable Map<String, Object> payload);

    /**
     * Optional eTag for optimistic concurrency ({@code If-Match} header). A null or blank value means no
     * precondition: the call is a plain upsert and creates the membership if it does not exist. Pass {@code "*"}
     * to replace only an existing membership (412 if absent), or the stored {@code eTag} to replace only that
     * version (412 if it changed). Pass the eTag exactly as returned by the server. A malformed value gives
     * HTTP 400; a value with characters outside printable ASCII is rejected by the HTTP client before sending,
     * with a {@code PubNubException} and no HTTP status.
     */
    SetMembership ifMatch(@Nullable String ifMatch);

    /**
     * Identifier of the Channel (entity A) to link. Required when {@code setMembership} creates the membership
     * (otherwise HTTP 400); on replace an optional assertion that must match the stored channel (a mismatch gives
     * HTTP 400). When not set it is not sent.
     */
    SetMembership channelId(@Nullable String channelId);

    /**
     * Identifier of the User (entity B) to link. Required when {@code setMembership} creates the membership
     * (otherwise HTTP 400); on replace an optional assertion that must match the stored user (a mismatch gives
     * HTTP 400). When not set it is not sent.
     */
    SetMembership userId(@Nullable String userId);
}