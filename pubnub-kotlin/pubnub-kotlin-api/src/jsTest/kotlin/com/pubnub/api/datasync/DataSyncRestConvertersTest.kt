package com.pubnub.api.datasync

import com.pubnub.api.models.consumer.datasync.PNDataSyncClassLevel
import com.pubnub.api.models.consumer.datasync.PNDataSyncPage
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataSyncRestConvertersTest {
    private fun has(obj: dynamic, key: String): Boolean = js("Object.prototype.hasOwnProperty").call(obj, key) as Boolean

    private fun isArrayOfEmptyString(value: dynamic): Boolean =
        js("Array.isArray")(value) as Boolean && value.length == 1 && value[0] == ""

    @Test
    fun listParamsUseNpmNamesAndJvmSortString() {
        val p: dynamic = DataSyncJsParams.list(
            className = "TestNode",
            classVersion = 2,
            classLevel = PNDataSyncClassLevel.SUBKEY,
            filterFast = "name == \"x\"",
            filter = null,
            sort = listOf(PNDataSyncSortField("name"), PNDataSyncSortField("updatedAt", ascending = false)),
            limit = 10,
            cursor = "abc",
        )
        assertEquals("TestNode", p["class"])
        assertEquals(2, p.classVersion)
        assertEquals("SubKey", p.classLevel)
        assertEquals("name == \"x\"", p.filterFast)
        assertFalse(has(p, "filter"))
        assertEquals("name,updatedAt:desc", p.sort)
        assertEquals(10, p.limit)
        assertEquals("abc", p.cursor)
    }

    @Test
    fun nullListParamsAreNotAssigned() {
        val p: dynamic = DataSyncJsParams.list(filterFast = null, filter = null, sort = emptyList(), limit = null, cursor = null)
        for (key in listOf("class", "classVersion", "classLevel", "filterFast", "filter", "sort", "limit", "cursor")) {
            assertFalse(has(p, key), key)
        }
    }

    @Test
    fun d11EmptyFilterFilterFastAndCursorAreSentAsArrayOfEmptyString() {
        val p: dynamic = DataSyncJsParams.list(filterFast = "", filter = "", sort = emptyList(), limit = 0, cursor = "")
        assertTrue(isArrayOfEmptyString(p.filter))
        assertTrue(isArrayOfEmptyString(p.filterFast))
        assertTrue(isArrayOfEmptyString(p.cursor))
        // npm 14.1.0 sends limit / class / ids natively when !== undefined: plain values, not arrays
        assertTrue(js("(function(v) { return v === 0; })")(p.limit) as Boolean)
    }

    @Test
    fun emptyClassNameAndParticipantIdsArePlainEmptyStrings() {
        val users: dynamic = DataSyncJsParams.list(
            className = "",
            filterFast = null,
            filter = null,
            sort = emptyList(),
            limit = null,
            cursor = null,
        )
        assertEquals("", users["class"])
        assertFalse(js("Array.isArray")(users["class"]) as Boolean)
        val memberships: dynamic = DataSyncJsParams.list(
            filterFast = null,
            filter = null,
            sort = emptyList(),
            limit = null,
            cursor = null,
        ) {
            it.userId = ""
            it.entityAId = ""
        }
        assertEquals("", memberships.userId)
        assertEquals("", memberships.entityAId)
    }

    @Test
    fun setPassesClassAndClassLevelOnlyWhenNonNull() {
        val p: dynamic = DataSyncJsParams.entityWrite(
            "setEntity",
            "e-1",
            "C",
            PNDataSyncClassLevel.SUBKEY,
            1,
            "active",
            mapOf("a" to 1),
            "etag-1",
        )
        assertEquals("e-1", p.id)
        assertEquals("C", p["class"])
        assertEquals("SubKey", p.classLevel)
        assertEquals(1, p.data.classVersion)
        assertEquals("active", p.data.status)
        assertEquals(1, p.data.payload.a)
        assertEquals("etag-1", p.ifMatchesEtag)

        val bare: dynamic = DataSyncJsParams.entityWrite("setEntity", "e-1", null, null, 1, null, null, null)
        assertFalse(has(bare, "class"))
        assertFalse(has(bare, "classLevel"))
        assertFalse(has(bare.data, "status"))
        assertFalse(has(bare.data, "payload"))
        assertFalse(has(bare, "ifMatchesEtag"))
    }

    @Test
    fun createWithoutIdLeavesIdOut() {
        val p: dynamic = DataSyncJsParams.entityWrite("createUser", null, null, null, 1, null, null)
        assertFalse(has(p, "id"))
    }

    @Test
    fun blankIfMatchIsOmitted() {
        assertFalse(has(DataSyncJsParams.remove("e-1", "  "), "ifMatchesEtag"))
        assertFalse(has(DataSyncJsParams.update("updateUser", "u-1", emptyList(), ""), "ifMatchesEtag"))
        assertEquals("*", DataSyncJsParams.remove("e-1", "*").ifMatchesEtag)
    }

    @Test
    fun membershipAndRelationshipIdsPassThroughWhenNonNull() {
        val m: dynamic = DataSyncJsParams.membershipWrite("setMembership", "m-1", null, "u-1", 1, null, null)
        assertFalse(has(m, "channelId"))
        assertEquals("u-1", m.userId)
        val r: dynamic = DataSyncJsParams.relationshipWrite("setRelationship", "r-1", "TestFriendship", "a", null, 1, null, null)
        assertEquals("TestFriendship", r["class"])
        assertEquals("a", r.entityAId)
        assertFalse(has(r, "entityBId"))
    }

    @Test
    fun entityResponseMapsToModel() {
        val response: dynamic = js(
            "({ status: 201, data: { id: 'e-1', entityClass: 'TestNode', entityClassVersion: 2, entityClassLevel: 'SubKey'," +
                " createdAt: 'c', updatedAt: 'u', eTag: 't', expiresAt: 'x', status: 'active', payload: { tags: ['a'] } } })"
        )
        assertEquals(201, DataSyncJsResults.status(response))
        val entity = DataSyncJsResults.entity("createEntity", response.data)
        assertEquals("e-1", entity.id)
        assertEquals("TestNode", entity.className)
        assertEquals(2, entity.classVersion)
        assertEquals("SubKey", entity.classLevel)
        assertEquals("active", entity.status)
        assertEquals(listOf<Any?>("a"), assertIs<List<*>>(entity.payload?.get("tags")))
    }

    @Test
    fun membershipAndRelationshipResponsesMapToModels() {
        val m = DataSyncJsResults.membership(
            "getMembership",
            js(
                "({ id: 'm-1', channelId: 'c-1', userId: 'u-1', relationshipClass: 'Membership', relationshipClassVersion: 1," +
                    " createdAt: 'c', updatedAt: 'u', eTag: 't', expiresAt: 'x' })"
            )
        )
        assertEquals("c-1", m.channelId)
        assertEquals("Membership", m.className)
        assertNull(m.status)
        assertNull(m.payload)
        val r = DataSyncJsResults.relationship(
            "getRelationship",
            js(
                "({ id: 'r-1', entityAId: 'a', entityBId: 'b', relationshipClass: 'TestFriendship', relationshipClassVersion: 3," +
                    " createdAt: 'c', updatedAt: 'u', eTag: 't', expiresAt: 'x' })"
            )
        )
        assertEquals("b", r.entityBId)
        assertEquals(3, r.classVersion)
    }

    @Test
    fun pageMapsMeta() {
        assertEquals(
            PNDataSyncPage("next-1", true, 20),
            DataSyncJsResults.page(js("({ meta: { next_cursor: 'next-1', has_next: true, limit: 20 } })"))
        )
        assertEquals(PNDataSyncPage(null, false, null), DataSyncJsResults.page(js("({ meta: { has_next: false, next_cursor: null } })")))
        assertEquals(PNDataSyncPage(), DataSyncJsResults.page(js("({})")))
    }

    @Test
    fun malformedResponseFailsMapping() {
        assertFailsWith<Throwable> { DataSyncJsResults.entity("getEntity", js("({ id: 5 })")) }
    }
}
