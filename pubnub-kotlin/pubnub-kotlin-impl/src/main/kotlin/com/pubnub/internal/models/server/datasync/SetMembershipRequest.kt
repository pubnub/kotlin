package com.pubnub.internal.models.server.datasync

internal data class SetMembershipRequest(
    val data: SetMembershipRequestData,
)

internal data class SetMembershipRequestData(
    // The relationship wire key — cannot reuse SetEntityRequest, which emits `entityClassVersion`.
    val relationshipClassVersion: Int,
    // Omitted from the wire payload when null — the SDK's Gson instance does not serialize nulls.
    val status: String? = null,
    val payload: Any? = null,
    // Creation identity for PUT-as-upsert. Used when the PUT creates the membership; on replace the server
    // treats them as immutable assertions (a mismatch is HTTP 400). Omitted from the wire payload when null.
    val channelId: String? = null,
    val userId: String? = null,
)
