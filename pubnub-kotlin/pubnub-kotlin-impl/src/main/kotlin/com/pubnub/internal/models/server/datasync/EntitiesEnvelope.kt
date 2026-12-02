package com.pubnub.internal.models.server.datasync

import com.google.gson.annotations.SerializedName

/**
 * List envelope for the DataSync get-all calls (`getEntities`, `getUsers`, `getChannels`, `getMemberships`,
 * `getRelationships`): a `data` array plus cursor-based pagination `meta` / `links`. The body carries no `status`;
 * results take it from the HTTP status code.
 */
data class EntitiesEnvelope<T>(
    val data: List<T> = emptyList(),
    val meta: EntitiesMeta? = null,
    val links: Map<String, String?>? = null,
)

data class EntitiesMeta(
    @SerializedName("next_cursor") val nextCursor: String? = null,
    @SerializedName("has_next") val hasNext: Boolean = false,
    val limit: Int? = null,
)
