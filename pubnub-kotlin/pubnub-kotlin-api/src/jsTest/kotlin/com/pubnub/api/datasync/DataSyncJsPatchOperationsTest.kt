package com.pubnub.api.datasync

import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataSyncJsPatchOperationsTest {
    private fun has(obj: dynamic, key: String): Boolean = js("Object.prototype.hasOwnProperty").call(obj, key) as Boolean

    @Test
    fun operationsAreSentInOrderWithoutGroupedFields() {
        val p: dynamic = DataSyncJsParams.update(
            "updateEntity",
            "e-1",
            listOf(PNJsonPatchOperation("test", "/payload/count", 5), PNJsonPatchOperation("replace", "/payload/count", 6)),
            null,
        )
        assertEquals("e-1", p.id)
        assertEquals(2, p.operations.length)
        assertEquals("test", p.operations[0].op)
        assertEquals(5, p.operations[0].value)
        assertEquals("replace", p.operations[1].op)
        assertEquals(6, p.operations[1].value)
        for (grouped in listOf("add", "replace", "remove", "move", "copy", "test")) {
            assertFalse(has(p, grouped), grouped)
        }
        assertFalse(has(p, "ifMatchesEtag"))
    }

    @Test
    fun nullValueIsAnOwnJsNull() {
        val ops: dynamic = DataSyncJsParams.patchOperations(
            "updateEntity",
            listOf(PNJsonPatchOperation("replace", "/payload/x", null), PNJsonPatchOperation("replace", "/payload/y", "v")),
        )
        assertTrue(has(ops[0], "value"))
        assertTrue(js("(function(v) { return v === null; })")(ops[0].value) as Boolean)
        assertEquals("v", ops[1].value)
        assertTrue((js("JSON.stringify")(ops[0]) as String).contains("\"value\":null"))
    }

    @Test
    fun duplicatePathsAreKept() {
        val ops: dynamic = DataSyncJsParams.patchOperations(
            "updateEntity",
            listOf(PNJsonPatchOperation("add", "/payload/tags/-", "a"), PNJsonPatchOperation("add", "/payload/tags/-", "b")),
        )
        assertEquals(2, ops.length)
        assertEquals("a", ops[0].value)
        assertEquals("b", ops[1].value)
    }

    @Test
    fun removeHasNoValueAndMoveCopyHaveFrom() {
        val ops: dynamic = DataSyncJsParams.patchOperations(
            "updateEntity",
            listOf(
                PNJsonPatchOperation("remove", "/payload/a", value = "ignored"),
                PNJsonPatchOperation("move", "/payload/b", from = "/payload/a"),
                PNJsonPatchOperation("copy", "/payload/c", from = "/payload/b"),
            ),
        )
        assertFalse(has(ops[0], "value"))
        assertFalse(has(ops[0], "from"))
        assertEquals("/payload/a", ops[1].from)
        assertEquals("/payload/b", ops[1].path)
        assertFalse(has(ops[1], "value"))
        assertEquals("copy", ops[2].op)
        assertEquals("/payload/b", ops[2].from)
    }

    @Test
    fun patchValueIsNormalized() {
        val ops: dynamic = DataSyncJsParams.patchOperations(
            "updateEntity",
            listOf(PNJsonPatchOperation("add", "/payload/a", mapOf("n" to null, "l" to listOf(1L)))),
        )
        assertFalse(has(ops[0].value, "n"))
        assertEquals(1, ops[0].value.l[0])
        assertNull(ops[0].value.n)
    }
}
