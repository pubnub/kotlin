package com.pubnub.internal.models.server.datasync

internal data class SetRelationshipRequest(
    val data: SetRelationshipRequestData,
)

internal data class SetRelationshipRequestData(
    // The relationship wire key — cannot reuse SetEntityRequest, which emits `entityClassVersion`.
    val relationshipClassVersion: Int,
    // Omitted from the wire payload when null — the SDK's Gson instance does not serialize nulls.
    val status: String? = null,
    val payload: Any? = null,
    // Creation identity for PUT-as-upsert, named after the wire keys (see CreateRelationshipRequestData); the
    // public `className` param maps to `relationshipClass`. Used when the PUT creates the relationship; on
    // replace the server treats them as immutable assertions compared per side (a mismatch is HTTP 400).
    // Omitted from the wire payload when null.
    val relationshipClass: String? = null,
    val entityAId: String? = null,
    val entityBId: String? = null,
)
