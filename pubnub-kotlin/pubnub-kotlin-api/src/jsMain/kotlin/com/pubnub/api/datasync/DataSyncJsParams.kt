package com.pubnub.api.datasync

import com.pubnub.api.models.consumer.datasync.PNDataSyncClassLevel
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import com.pubnub.kmp.dataSyncJsValue
import com.pubnub.kmp.queryValue

/**
 * Builds the npm `pubnub.dataSync.*` parameter objects (npm 14.1.0, `src/core/types/api/data-sync.ts`).
 *
 * W2: a Kotlin `null` is never assigned to a request field; the field is left out, the same as "not sent" on JVM.
 * A blank `ifMatch` is left out too (`DataSync.kt`: null or blank means no precondition).
 *
 * The builders throw [IllegalArgumentException] for a payload or patch value that can't be sent (see
 * [com.pubnub.kmp.dataSyncJsValue]); `DataSyncImpl` turns that into a failed future before any I/O.
 */
internal object DataSyncJsParams {
    fun id(id: String): dynamic = obj { it.id = id }

    fun remove(id: String, ifMatch: String?): dynamic =
        obj {
            it.id = id
            ifMatch?.takeIf { v -> v.isNotBlank() }?.let { v -> it.ifMatchesEtag = v }
        }

    /** `data` of every create / set call. */
    fun data(op: String, classVersion: Int, status: String?, payload: Any?): dynamic =
        obj {
            it.classVersion = classVersion
            status?.let { v -> it.status = v }
            payload?.let { v -> it.payload = dataSyncJsValue(op, v, "payload") }
        }

    /** create / set of Entity, User and Channel. [ifMatch] is only used by set. */
    fun entityWrite(
        op: String,
        id: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String? = null,
    ): dynamic =
        obj {
            id?.let { v -> it.id = v }
            className?.let { v -> it["class"] = v }
            classLevel?.let { v -> it.classLevel = v.value }
            it.data = data(op, classVersion, status, payload)
            ifMatch?.takeIf { v -> v.isNotBlank() }?.let { v -> it.ifMatchesEtag = v }
        }

    /** create / set Membership. */
    fun membershipWrite(
        op: String,
        id: String?,
        channelId: String?,
        userId: String?,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String? = null,
    ): dynamic =
        obj {
            id?.let { v -> it.id = v }
            channelId?.let { v -> it.channelId = v }
            userId?.let { v -> it.userId = v }
            it.data = data(op, classVersion, status, payload)
            ifMatch?.takeIf { v -> v.isNotBlank() }?.let { v -> it.ifMatchesEtag = v }
        }

    /** create / set Relationship. */
    fun relationshipWrite(
        op: String,
        id: String?,
        className: String?,
        entityAId: String?,
        entityBId: String?,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String? = null,
    ): dynamic =
        obj {
            id?.let { v -> it.id = v }
            className?.let { v -> it["class"] = v }
            entityAId?.let { v -> it.entityAId = v }
            entityBId?.let { v -> it.entityBId = v }
            it.data = data(op, classVersion, status, payload)
            ifMatch?.takeIf { v -> v.isNotBlank() }?.let { v -> it.ifMatchesEtag = v }
        }

    /**
     * update*: the operations go to npm's ordered `operations`, one entry per [PNJsonPatchOperation], in the given
     * order. The grouped fields (`add`, `replace`, ...) are never set: npm rejects combining them with `operations`.
     */
    fun update(op: String, id: String, operations: List<PNJsonPatchOperation>, ifMatch: String?): dynamic =
        obj {
            it.id = id
            it.operations = patchOperations(op, operations)
            ifMatch?.takeIf { v -> v.isNotBlank() }?.let { v -> it.ifMatchesEtag = v }
        }

    /**
     * One npm `JsonPatchOperationInput` per operation, built directly (never through the payload map rules):
     * remove → `{ op, path }`; move / copy → `{ op, from, path }`; everything else, including an unknown `op` (npm's
     * own validation rejects it before I/O) → `{ op, path, value }`. `value` is always an own property, with JS
     * `null` for a Kotlin `null`: npm requires `'value' in operation` and sends `"value": null`.
     */
    fun patchOperations(op: String, operations: List<PNJsonPatchOperation>): dynamic {
        val array: dynamic = js("[]")
        for (operation in operations) {
            val entry = obj {
                it.op = operation.op
                it.path = operation.path
                when (operation.op) {
                    "remove" -> Unit
                    "move", "copy" -> operation.from?.let { v -> it.from = v }
                    else -> it.value = operation.value?.let { v -> dataSyncJsValue(op, v, "value") }
                }
            }
            array.push(entry)
        }
        return array
    }

    /**
     * get*s. `limit`, the class name and the participant-id filters are assigned as given when non-null (npm 14.1.0
     * sends `0` / `""`); `filter`, `filterFast` and `cursor` go through the D11 [queryValue] shim.
     */
    fun list(
        className: String? = null,
        classVersion: Int? = null,
        classLevel: PNDataSyncClassLevel? = null,
        filterFast: String?,
        filter: String?,
        sort: List<PNDataSyncSortField>,
        limit: Int?,
        cursor: String?,
        extra: (dynamic) -> Unit = {},
    ): dynamic =
        obj {
            className?.let { v -> it["class"] = v }
            classVersion?.let { v -> it.classVersion = v }
            classLevel?.let { v -> it.classLevel = v.value }
            filterFast?.let { v -> it.filterFast = queryValue(v) }
            filter?.let { v -> it.filter = queryValue(v) }
            DataSyncPlatformSupport.sortParam(sort).takeIf { v -> v.isNotEmpty() }?.let { v -> it.sort = v }
            limit?.let { v -> it.limit = v }
            cursor?.let { v -> it.cursor = queryValue(v) }
            extra(it)
        }

    private inline fun obj(block: (dynamic) -> Unit): dynamic {
        val result: dynamic = js("({})")
        block(result)
        return result
    }
}
