package com.pubnub.internal.endpoints.datasync

import com.github.tomakehurst.wiremock.client.MappingBuilder
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.patch
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.pubnub.api.legacy.BaseTest
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The DataSync service sends the result status only on the HTTP status line; the body is `{ "data": ... }` (plus
 * `meta` / `links` for lists) with no `status` key. Every create / get / get-all / update result must therefore carry
 * the HTTP code. Create stubs omit the body `status` (the live shape); the others plant a bogus body `status` to prove
 * the HTTP code wins over it. `set*` and `remove*` are covered in the per-resource write tests.
 */
class DataSyncResultStatusTest : BaseTest() {
    private val base = "/v1/datasync/subkeys/mySubscribeKey"
    private val operations = listOf(PNJsonPatchOperation(op = "replace", path = "/status", value = "inactive"))

    // --- user

    @Test
    fun createUser_returns_http_201() {
        stub(post(urlPathEqualTo("$base/users")), 201, OBJECT_BODY)
        assertEquals(201, pubnub.dataSync.createUser(classVersion = 1, userId = "id1").sync().status)
    }

    @Test
    fun getUser_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/users/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getUser(userId = "id1").sync().status)
    }

    @Test
    fun getUsers_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/users")), 200, LIST_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getUsers().sync().status)
    }

    @Test
    fun updateUser_returns_http_200_not_body_status() {
        stub(patch(urlPathEqualTo("$base/users/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.updateUser(userId = "id1", operations = operations).sync().status)
    }

    // --- channel

    @Test
    fun createChannel_returns_http_201() {
        stub(post(urlPathEqualTo("$base/channels")), 201, OBJECT_BODY)
        assertEquals(201, pubnub.dataSync.createChannel(classVersion = 1, channelId = "id1").sync().status)
    }

    @Test
    fun getChannel_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/channels/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getChannel(channelId = "id1").sync().status)
    }

    @Test
    fun getChannels_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/channels")), 200, LIST_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getChannels().sync().status)
    }

    @Test
    fun updateChannel_returns_http_200_not_body_status() {
        stub(patch(urlPathEqualTo("$base/channels/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.updateChannel(channelId = "id1", operations = operations).sync().status)
    }

    // --- entity

    @Test
    fun createEntity_returns_http_201() {
        stub(post(urlPathEqualTo("$base/entities")), 201, OBJECT_BODY)
        assertEquals(201, pubnub.dataSync.createEntity(className = "TestNode", classVersion = 1).sync().status)
    }

    @Test
    fun getEntity_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/entities/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getEntity(entityId = "id1").sync().status)
    }

    @Test
    fun getEntities_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/entities")), 200, LIST_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getEntities(className = "TestNode").sync().status)
    }

    @Test
    fun updateEntity_returns_http_200_not_body_status() {
        stub(patch(urlPathEqualTo("$base/entities/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.updateEntity(entityId = "id1", operations = operations).sync().status)
    }

    // --- membership

    @Test
    fun createMembership_returns_http_201() {
        stub(post(urlPathEqualTo("$base/memberships")), 201, OBJECT_BODY)
        assertEquals(
            201,
            pubnub.dataSync.createMembership(channelId = "c1", userId = "u1", classVersion = 1).sync().status,
        )
    }

    @Test
    fun getMembership_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/memberships/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getMembership(membershipId = "id1").sync().status)
    }

    @Test
    fun getMemberships_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/memberships")), 200, LIST_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getMemberships().sync().status)
    }

    @Test
    fun updateMembership_returns_http_200_not_body_status() {
        stub(patch(urlPathEqualTo("$base/memberships/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(
            200,
            pubnub.dataSync.updateMembership(membershipId = "id1", operations = operations).sync().status,
        )
    }

    // --- relationship

    @Test
    fun createRelationship_returns_http_201() {
        stub(post(urlPathEqualTo("$base/relationships")), 201, OBJECT_BODY)
        assertEquals(
            201,
            pubnub.dataSync.createRelationship(
                entityAId = "a1",
                entityBId = "b1",
                className = "TestFriendship",
                classVersion = 1,
            ).sync().status,
        )
    }

    @Test
    fun getRelationship_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/relationships/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getRelationship(relationshipId = "id1").sync().status)
    }

    @Test
    fun getRelationships_returns_http_200_not_body_status() {
        stub(get(urlPathEqualTo("$base/relationships")), 200, LIST_BODY_WITH_STATUS)
        assertEquals(200, pubnub.dataSync.getRelationships(className = "TestFriendship").sync().status)
    }

    @Test
    fun updateRelationship_returns_http_200_not_body_status() {
        stub(patch(urlPathEqualTo("$base/relationships/id1")), 200, OBJECT_BODY_WITH_STATUS)
        assertEquals(
            200,
            pubnub.dataSync.updateRelationship(relationshipId = "id1", operations = operations).sync().status,
        )
    }

    private fun stub(
        request: MappingBuilder,
        httpStatus: Int,
        body: String,
    ) {
        stubFor(request.willReturn(aResponse().withStatus(httpStatus).withBody(body)))
    }

    private companion object {
        const val OBJECT_BODY = """{"data":{"id":"id1"}}"""
        const val OBJECT_BODY_WITH_STATUS = """{"status":999,"data":{"id":"id1"}}"""
        const val LIST_BODY_WITH_STATUS = """{"status":999,"data":[]}"""
    }
}
