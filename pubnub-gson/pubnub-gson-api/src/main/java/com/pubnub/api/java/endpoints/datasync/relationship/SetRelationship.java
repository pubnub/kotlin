package com.pubnub.api.java.endpoints.datasync.relationship;

import com.pubnub.api.java.endpoints.Endpoint;
import com.pubnub.api.java.models.consumer.datasync.relationship.PNDataSyncSetRelationshipResult;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * @see com.pubnub.api.java.datasync.DataSync#setRelationship(String, int)
 */
public interface SetRelationship extends Endpoint<PNDataSyncSetRelationshipResult> {
    /**
     * Optional status to store with the relationship. Because {@code setRelationship} replaces the relationship
     * in full, leaving this unset clears any previously stored status rather than preserving it.
     */
    SetRelationship status(@Nullable String status);

    /**
     * Optional replacement payload (arbitrary JSON object). Because {@code setRelationship} replaces the
     * relationship in full, leaving this unset clears any previously stored payload rather than preserving it.
     */
    SetRelationship payload(@Nullable Map<String, Object> payload);

    /**
     * Optional eTag for optimistic concurrency ({@code If-Match} header). A null or blank value means no
     * precondition: the call is a plain upsert and creates the relationship if it does not exist. Pass
     * {@code "*"} to replace only an existing relationship (412 if absent), or the stored {@code eTag} to replace
     * only that version (412 if it changed). Pass the eTag exactly as returned by the server. A malformed value
     * gives HTTP 400; a value with characters outside printable ASCII is rejected by the HTTP client before
     * sending, with a {@code PubNubException} and no HTTP status.
     */
    SetRelationship ifMatch(@Nullable String ifMatch);

    /**
     * Identifier of entity A to link. Required when {@code setRelationship} creates the relationship (otherwise
     * HTTP 400). On replace an optional assertion compared per side: pass it in the order the relationship was
     * created, or leave it unset; swapped sides give HTTP 400 even for the same pair. When not set it is not sent.
     */
    SetRelationship entityAId(@Nullable String entityAId);

    /**
     * Identifier of entity B to link. Required when {@code setRelationship} creates the relationship (otherwise
     * HTTP 400). On replace an optional assertion compared per side, see {@link #entityAId(String)}. When not set
     * it is not sent.
     */
    SetRelationship entityBId(@Nullable String entityBId);

    /**
     * Relationship class identifier. Required when {@code setRelationship} creates the relationship (otherwise
     * HTTP 400); on replace an optional assertion that must match the stored class (a mismatch gives HTTP 400).
     * When not set it is not sent.
     */
    SetRelationship className(@Nullable String className);
}
