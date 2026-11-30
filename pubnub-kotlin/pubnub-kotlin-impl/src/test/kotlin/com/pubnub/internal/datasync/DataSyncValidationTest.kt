package com.pubnub.internal.datasync

import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.absent
import com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.anyUrl
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.verify
import com.pubnub.api.PubNubError
import com.pubnub.api.PubNubException
import com.pubnub.api.legacy.BaseTest
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Local validation shared by the DataSync endpoints. Only a blank sort property is rejected locally (the server would
 * silently drop it). A blank `className` is not checked locally on any API: it is sent as is and the server rejects it
 * with HTTP 400 / DS-0004, covered by `DataSyncBlankValueIntegrationTest`.
 */
class DataSyncValidationTest : BaseTest() {
    private val usersPath = "/v1/datasync/subkeys/mySubscribeKey/users"
    private val channelsPath = "/v1/datasync/subkeys/mySubscribeKey/channels"
    private val entitiesPath = "/v1/datasync/subkeys/mySubscribeKey/entities"
    private val relationshipsPath = "/v1/datasync/subkeys/mySubscribeKey/relationships"
    private val blankOnly = listOf(PNDataSyncSortField(" "))
    private val blankAmongOthers =
        listOf(PNDataSyncSortField("name"), PNDataSyncSortField(""), PNDataSyncSortField("x"))

    private fun assertRejectedOffline(
        expected: PubNubError,
        call: () -> Unit,
    ) {
        val e = assertThrows(PubNubException::class.java) { call() }
        assertEquals(expected, e.pubnubError)
        verify(0, anyRequestedFor(anyUrl()))
    }

    @Test
    fun blank_sort_property_is_rejected_on_every_list_endpoint() {
        listOf(blankOnly, blankAmongOthers).forEach { sort ->
            assertRejectedOffline(PubNubError.INVALID_ARGUMENTS) {
                pubnub.dataSync.getEntities(className = "TestUser", sort = sort).sync()
            }
            assertRejectedOffline(PubNubError.INVALID_ARGUMENTS) { pubnub.dataSync.getUsers(sort = sort).sync() }
            assertRejectedOffline(PubNubError.INVALID_ARGUMENTS) { pubnub.dataSync.getChannels(sort = sort).sync() }
            assertRejectedOffline(PubNubError.INVALID_ARGUMENTS) { pubnub.dataSync.getMemberships(sort = sort).sync() }
            assertRejectedOffline(PubNubError.INVALID_ARGUMENTS) {
                pubnub.dataSync.getRelationships(className = "TestFriendship", sort = sort).sync()
            }
        }
    }

    @Test
    fun blank_className_on_list_is_sent_to_the_server_as_is() {
        listOf(usersPath, channelsPath, entitiesPath, relationshipsPath).forEach { path ->
            stubFor(get(urlPathEqualTo(path)).willReturn(aResponse().withBody("""{"status":200,"data":[]}""")))
        }

        listOf("", " ").forEach { blank ->
            pubnub.dataSync.getUsers(className = blank).sync()
            pubnub.dataSync.getChannels(className = blank).sync()
            pubnub.dataSync.getEntities(className = blank).sync()
            pubnub.dataSync.getRelationships(className = blank).sync()

            verify(getRequestedFor(urlPathEqualTo(usersPath)).withQueryParam("entity_class", equalTo(blank)))
            verify(getRequestedFor(urlPathEqualTo(channelsPath)).withQueryParam("entity_class", equalTo(blank)))
            verify(getRequestedFor(urlPathEqualTo(entitiesPath)).withQueryParam("entity_class", equalTo(blank)))
            verify(
                getRequestedFor(urlPathEqualTo(relationshipsPath)).withQueryParam("relationship_class", equalTo(blank)),
            )
        }
    }

    @Test
    fun blank_className_on_create_is_sent_to_the_server_as_is() {
        listOf(usersPath, channelsPath, entitiesPath, relationshipsPath).forEach { path ->
            stubFor(post(urlPathEqualTo(path)).willReturn(aResponse().withBody("""{"data":{"id":"x"}}""")))
        }

        listOf("", " ").forEach { blank ->
            pubnub.dataSync.createUser(classVersion = 1, className = blank).sync()
            pubnub.dataSync.createChannel(classVersion = 1, className = blank).sync()
            pubnub.dataSync.createEntity(className = blank, classVersion = 1).sync()
            pubnub.dataSync.createRelationship(
                entityAId = "a",
                entityBId = "b",
                className = blank,
                classVersion = 1,
            ).sync()

            verify(postRequestedFor(urlPathEqualTo(usersPath)).withRequestBody(classIs("entityClass", blank)))
            verify(postRequestedFor(urlPathEqualTo(channelsPath)).withRequestBody(classIs("entityClass", blank)))
            verify(postRequestedFor(urlPathEqualTo(entitiesPath)).withRequestBody(classIs("entityClass", blank)))
            verify(
                postRequestedFor(urlPathEqualTo(relationshipsPath))
                    .withRequestBody(classIs("relationshipClass", blank)),
            )
        }
    }

    private fun classIs(
        field: String,
        value: String,
    ) = matchingJsonPath("$.data.$field", equalTo(value))

    @Test
    fun null_className_and_non_blank_sort_still_reach_the_wire() {
        stubFor(get(urlPathEqualTo(usersPath)).willReturn(aResponse().withBody("""{"status":200,"data":[]}""")))

        pubnub.dataSync.getUsers(sort = listOf(PNDataSyncSortField("name"))).sync()

        verify(
            getRequestedFor(urlPathEqualTo(usersPath))
                .withQueryParam("entity_class", absent())
                .withQueryParam("sort", equalTo("name")),
        )
    }
}
