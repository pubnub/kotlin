package com.pubnub.api.java.endpoints.datasync.relationship;

import com.pubnub.api.java.endpoints.Endpoint;
import com.pubnub.api.java.models.consumer.datasync.relationship.PNDataSyncUpdateRelationshipResult;
import org.jetbrains.annotations.Nullable;

/**
 * @see com.pubnub.api.java.datasync.DataSync#updateRelationship(String, java.util.List)
 */
public interface UpdateRelationship extends Endpoint<PNDataSyncUpdateRelationshipResult> {
    /**
     * Optional eTag for optimistic concurrency ({@code If-Match} header). A null or blank value means no
     * precondition: the patch is applied unconditionally. Pass the stored {@code eTag} to apply it only to that
     * version (412 if it changed). Pass the eTag exactly as returned by the server. A malformed value gives
     * HTTP 400; a value with characters outside printable ASCII is rejected by the HTTP client before sending,
     * with a {@code PubNubException} and no HTTP status.
     */
    UpdateRelationship ifMatch(@Nullable String ifMatch);
}
