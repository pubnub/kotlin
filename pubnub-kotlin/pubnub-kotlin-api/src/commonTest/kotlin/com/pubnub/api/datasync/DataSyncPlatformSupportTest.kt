package com.pubnub.api.datasync

import com.pubnub.api.PubNubError
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class DataSyncPlatformSupportTest {
    @Test
    fun blankIdFailsWithJvmMessage() {
        for (id in listOf("", "  ")) {
            val failure = DataSyncPlatformSupport.localCheckId(id)
            assertEquals(PubNubError.ENTITY_ID_MISSING, failure?.error)
            assertEquals(PubNubError.ENTITY_ID_MISSING.message, failure?.message)
        }
        assertNull(DataSyncPlatformSupport.localCheckId("id-1"))
    }

    @Test
    fun emptyOperationsFailWithJvmMessage() {
        val failure = DataSyncPlatformSupport.localCheckOperations(emptyList())
        assertEquals(PubNubError.JSON_PATCH_OPERATIONS_MISSING, failure?.error)
        assertEquals(PubNubError.JSON_PATCH_OPERATIONS_MISSING.message, failure?.message)
        assertNull(DataSyncPlatformSupport.localCheckOperations(listOf(PNJsonPatchOperation("remove", "/payload/x"))))
    }

    @Test
    fun updateChecksIdBeforeOperations() {
        assertEquals(PubNubError.ENTITY_ID_MISSING, DataSyncPlatformSupport.localCheckUpdate("", emptyList())?.error)
        assertEquals(
            PubNubError.JSON_PATCH_OPERATIONS_MISSING,
            DataSyncPlatformSupport.localCheckUpdate("id", emptyList())?.error
        )
    }

    @Test
    fun blankSortPropertyFailsWithJvmMessage() {
        val failure = DataSyncPlatformSupport.localCheckSort(listOf(PNDataSyncSortField("name"), PNDataSyncSortField(" ")))
        assertEquals(PubNubError.INVALID_ARGUMENTS, failure?.error)
        assertEquals("DataSync sort property must not be blank.", failure?.message)
        assertNull(DataSyncPlatformSupport.localCheckSort(emptyList()))
        assertNull(DataSyncPlatformSupport.localCheckSort(listOf(PNDataSyncSortField("name"))))
    }

    @Test
    fun failureBecomesPreIoPubNubException() {
        val exception = DataSyncPlatformSupport.localCheckId("")!!.toException()
        assertEquals(0, exception.statusCode)
        assertEquals(PubNubError.ENTITY_ID_MISSING.message, exception.message)
        assertIs<IllegalArgumentException>(exception.cause)
    }

    @Test
    fun sortParamMatchesJvmWire() {
        assertEquals("", DataSyncPlatformSupport.sortParam(emptyList()))
        assertEquals(
            "name,updatedAt:desc",
            DataSyncPlatformSupport.sortParam(
                listOf(PNDataSyncSortField("name"), PNDataSyncSortField("updatedAt", ascending = false))
            )
        )
    }
}
