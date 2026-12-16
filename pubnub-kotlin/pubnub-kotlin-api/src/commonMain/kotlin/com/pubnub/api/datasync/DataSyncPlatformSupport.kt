package com.pubnub.api.datasync

import com.pubnub.api.PubNubError
import com.pubnub.api.PubNubException
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation

/**
 * A DataSync input rejected before any I/O by a local check on the non-JVM targets.
 *
 * [message] is the exact text the JVM endpoint uses for the same check, so the resulting [PubNubException] message
 * matches JVM. [error] identifies the check; it is not exposed to callers.
 */
internal data class DataSyncLocalFailure(val error: PubNubError, val message: String) {
    fun toException(): PubNubException = DataSyncPlatformSupport.preIoFailure(IllegalArgumentException(message))
}

/**
 * Local checks shared by the JS and Apple `DataSync` implementations. JVM never calls this: the JVM endpoints run the
 * same checks in `validateParams()` (see `pubnub-kotlin-impl` `DataSyncValidation.kt` and the `*Endpoint.kt`
 * classes). Keep the two in sync.
 *
 * Only the checks JVM has are here (the review-rules endpoints rule: values in the URL path, values the server
 * silently accepts). Everything else in the body or query is left to the server.
 */
internal object DataSyncPlatformSupport {
    /** JVM text of the blank-sort check (`DataSyncValidation.kt`). */
    const val BLANK_SORT_MESSAGE = "DataSync sort property must not be blank."

    /** A blank id that goes into the URL path (get/set/update/remove of a single record). */
    fun localCheckId(id: String): DataSyncLocalFailure? =
        if (id.isBlank()) {
            DataSyncLocalFailure(PubNubError.ENTITY_ID_MISSING, PubNubError.ENTITY_ID_MISSING.message)
        } else {
            null
        }

    /** An empty JSON Patch list (update*). */
    fun localCheckOperations(operations: List<PNJsonPatchOperation>): DataSyncLocalFailure? =
        if (operations.isEmpty()) {
            DataSyncLocalFailure(
                PubNubError.JSON_PATCH_OPERATIONS_MISSING,
                PubNubError.JSON_PATCH_OPERATIONS_MISSING.message
            )
        } else {
            null
        }

    /** A blank sort property (get*s); the server would silently drop it. */
    fun localCheckSort(sort: List<PNDataSyncSortField>): DataSyncLocalFailure? =
        if (sort.any { it.property.isBlank() }) {
            DataSyncLocalFailure(PubNubError.INVALID_ARGUMENTS, BLANK_SORT_MESSAGE)
        } else {
            null
        }

    /** Id check, then the patch-list check: the JVM `update*` order. */
    fun localCheckUpdate(id: String, operations: List<PNJsonPatchOperation>): DataSyncLocalFailure? =
        localCheckId(id) ?: localCheckOperations(operations)

    /** The JVM wire form of a sort list: `prop` or `prop:desc`, comma-separated. Empty for an empty list. */
    fun sortParam(sort: List<PNDataSyncSortField>): String =
        sort.joinToString(",") {
            if (it.ascending) {
                it.property
            } else {
                "${it.property}:desc"
            }
        }

    /**
     * A failure raised before any I/O: `statusCode = 0`, the message of [cause], and [cause] itself as the typed cause
     * (`IllegalArgumentException` for invalid input, `UnsupportedOperationException` for a missing native capability).
     */
    fun preIoFailure(cause: Throwable): PubNubException = PubNubException(errorMessage = cause.message, cause = cause)
}
