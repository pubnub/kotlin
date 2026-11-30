package com.pubnub.api.java.endpoints.datasync.entity;

import com.pubnub.api.java.endpoints.Endpoint;
import com.pubnub.api.java.models.consumer.datasync.PNDataSyncClassLevel;
import com.pubnub.api.java.models.consumer.datasync.entity.PNDataSyncSetEntityResult;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * @see com.pubnub.api.java.datasync.DataSync#setEntity(String, int)
 */
public interface SetEntity extends Endpoint<PNDataSyncSetEntityResult> {
    /**
     * Optional entity status.
     */
    SetEntity status(@Nullable String status);

    /**
     * Optional arbitrary JSON object payload.
     */
    SetEntity payload(@Nullable Map<String, Object> payload);

    /**
     * Optional eTag for optimistic concurrency ({@code If-Match} header). A null or blank value means no
     * precondition: the call is a plain upsert and creates the entity if it does not exist. Pass {@code "*"} to
     * replace only an existing entity (412 if absent), or the stored {@code eTag} to replace only that version
     * (412 if it changed). Pass the eTag exactly as returned by the server. A malformed value gives HTTP 400;
     * a value with characters outside printable ASCII is rejected by the HTTP client before sending, with a
     * {@code PubNubException} and no HTTP status.
     */
    SetEntity ifMatch(@Nullable String ifMatch);

    /**
     * Entity class identifier. Required when {@code setEntity} creates the entity (otherwise HTTP 400); on
     * replace an optional assertion that must match the stored class (a mismatch gives HTTP 400). When not set
     * it is not sent.
     */
    SetEntity className(@Nullable String className);

    /**
     * Optional level at which the entity class is defined. Disambiguates a class defined at more than one level
     * when creating; on replace it must match the stored level (a mismatch gives HTTP 400). When not set it is
     * not sent.
     */
    SetEntity classLevel(@Nullable PNDataSyncClassLevel classLevel);
}
