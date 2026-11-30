package com.pubnub.internal.models.server.datasync

internal data class SetEntityRequest(
    val data: SetEntityRequestData,
)

internal data class SetEntityRequestData(
    val entityClassVersion: Int,
    // Omitted from the wire payload when null — the SDK's Gson instance does not serialize nulls.
    val status: String? = null,
    val payload: Any? = null,
    // Creation identity for PUT-as-upsert. Used when the PUT creates the record; on replace the server treats
    // them as immutable assertions (a mismatch is HTTP 400). Omitted from the wire payload when null.
    val entityClass: String? = null,
    val entityClassLevel: String? = null,
)
