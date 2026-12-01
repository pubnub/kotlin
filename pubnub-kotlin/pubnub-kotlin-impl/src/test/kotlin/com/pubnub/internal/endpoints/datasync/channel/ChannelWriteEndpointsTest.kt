package com.pubnub.internal.endpoints.datasync.channel

import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.absent
import com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.anyUrl
import com.github.tomakehurst.wiremock.client.WireMock.delete
import com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.equalToJson
import com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath
import com.github.tomakehurst.wiremock.client.WireMock.patch
import com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.put
import com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.verify
import com.pubnub.api.PubNubError
import com.pubnub.api.PubNubException
import com.pubnub.api.legacy.BaseTest
import com.pubnub.api.models.consumer.datasync.PNDataSyncClassLevel
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * WireMock coverage for the /channels write endpoints (create/set/update/remove): the versioned channel
 * Content-Type (not the entity one), the JSON-Patch Content-Type, the `If-Match` header and the `/channels/{id}`
 * paths, which live only in the Retrofit annotations. Also guards that a blank id / empty patch never reaches the
 * wire.
 */
class ChannelWriteEndpointsTest : BaseTest() {
    private val collectionPath = "/v1/datasync/subkeys/mySubscribeKey/channels"
    private val itemPath = "/v1/datasync/subkeys/mySubscribeKey/channels/c1"
    private val channelContentType = "application/vnd.pubnub.objects.channel+json;version=1"
    private val jsonPatchContentType = "application/json-patch+json"
    private val channelBody = """{"data":{"id":"c1"}}"""
    private val operations = listOf(PNJsonPatchOperation(op = "replace", path = "/status", value = "inactive"))

    @Test
    fun create_posts_to_channels_with_the_versioned_channel_content_type() {
        stubFor(post(urlPathEqualTo(collectionPath)).willReturn(aResponse().withBody(channelBody)))

        pubnub.dataSync.createChannel(classVersion = 1, channelId = "c1").sync()

        verify(
            postRequestedFor(urlPathEqualTo(collectionPath))
                .withHeader("Content-Type", equalTo(channelContentType)),
        )
    }

    @Test
    fun set_puts_to_channels_id_with_the_versioned_content_type_and_if_match() {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody(channelBody)))

        pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1, status = "active", ifMatch = "etag-1").sync()

        verify(
            putRequestedFor(urlPathEqualTo(itemPath))
                .withHeader("Content-Type", equalTo(channelContentType))
                .withHeader("If-Match", equalTo("etag-1")),
        )
    }

    @Test
    fun update_patches_channels_id_with_the_json_patch_content_type_and_if_match() {
        stubFor(patch(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody(channelBody)))

        pubnub.dataSync.updateChannel(channelId = "c1", operations = operations, ifMatch = "etag-2").sync()

        verify(
            patchRequestedFor(urlPathEqualTo(itemPath))
                .withHeader("Content-Type", equalTo(jsonPatchContentType))
                .withHeader("If-Match", equalTo("etag-2")),
        )
    }

    @Test
    fun remove_deletes_channels_id_with_if_match() {
        stubFor(delete(urlPathEqualTo(itemPath)).willReturn(aResponse().withStatus(200)))

        pubnub.dataSync.removeChannel(channelId = "c1", ifMatch = "etag-3").sync()

        verify(
            deleteRequestedFor(urlPathEqualTo(itemPath))
                .withHeader("If-Match", equalTo("etag-3")),
        )
    }

    @Test
    fun if_match_is_absent_when_not_supplied() {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody(channelBody)))
        stubFor(patch(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody(channelBody)))
        stubFor(delete(urlPathEqualTo(itemPath)).willReturn(aResponse().withStatus(200)))

        pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1).sync()
        pubnub.dataSync.updateChannel(channelId = "c1", operations = operations).sync()
        pubnub.dataSync.removeChannel(channelId = "c1").sync()

        verify(putRequestedFor(urlPathEqualTo(itemPath)).withHeader("If-Match", absent()))
        verify(patchRequestedFor(urlPathEqualTo(itemPath)).withHeader("If-Match", absent()))
        verify(deleteRequestedFor(urlPathEqualTo(itemPath)).withHeader("If-Match", absent()))
    }

    @Test
    fun blank_channelId_on_set_update_remove_throws_and_never_reaches_the_wire() {
        assertRejected(PubNubError.ENTITY_ID_MISSING) {
            pubnub.dataSync.setChannel(channelId = " ", classVersion = 1).sync()
        }
        assertRejected(PubNubError.ENTITY_ID_MISSING) {
            pubnub.dataSync.updateChannel(channelId = " ", operations = operations).sync()
        }
        assertRejected(PubNubError.ENTITY_ID_MISSING) {
            pubnub.dataSync.removeChannel(channelId = " ").sync()
        }
    }

    @Test
    fun empty_operations_on_update_throws_and_never_reaches_the_wire() {
        assertRejected(PubNubError.JSON_PATCH_OPERATIONS_MISSING) {
            pubnub.dataSync.updateChannel(channelId = "c1", operations = emptyList()).sync()
        }
    }

    // --- set* is an upsert (PUT create-or-replace).

    @Test
    fun set_returns_http_201_status_when_created() {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withStatus(201).withBody("""{"data":{"id":"c1"}}""")))

        val result = pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1).sync()

        assertEquals(201, result.status)
    }

    @Test
    fun set_returns_http_200_status_when_replaced() {
        // A body `status` must not win over the HTTP status code.
        stubFor(
            put(urlPathEqualTo(itemPath))
                .willReturn(aResponse().withStatus(200).withBody("""{"status":999,"data":{"id":"c1"}}""")),
        )

        val result = pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1).sync()

        assertEquals(200, result.status)
    }

    @Test
    fun set_sends_creation_identity_in_body() {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody("""{"data":{"id":"c1"}}""")))

        pubnub.dataSync.setChannel(
            channelId = "c1",
            classVersion = 1,
            className = "cls-x",
            classLevel = PNDataSyncClassLevel.SUBKEY,
        ).sync()

        verify(
            putRequestedFor(urlPathEqualTo(itemPath))
                .withRequestBody(matchingJsonPath("$.data.entityClass", equalTo("cls-x")))
                .withRequestBody(matchingJsonPath("$.data.entityClassLevel", equalTo(PNDataSyncClassLevel.SUBKEY.value))),
        )
    }

    @Test
    fun set_without_creation_identity_sends_no_identity_keys() {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody("""{"data":{"id":"c1"}}""")))

        pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1).sync()

        verify(
            putRequestedFor(urlPathEqualTo(itemPath))
                .withRequestBody(equalToJson("""{"data":{"entityClassVersion":1}}""")),
        )
    }

    @Test
    fun set_with_wildcard_if_match_sends_if_match_star() {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody("""{"data":{"id":"c1"}}""")))

        pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1, ifMatch = "*").sync()

        verify(putRequestedFor(urlPathEqualTo(itemPath)).withHeader("If-Match", equalTo("*")))
    }

    @Test
    fun blank_className_on_set_is_sent_to_the_server_as_is() {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody("""{"data":{"id":"c1"}}""")))

        listOf("", " ").forEach { blank ->
            pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1, className = blank).sync()

            verify(
                putRequestedFor(urlPathEqualTo(itemPath))
                    .withRequestBody(matchingJsonPath("$.data.entityClass", equalTo(blank))),
            )
        }
    }

    // --- ifMatch characterization (docs-only decision): no local validation on any of the 15 write endpoints.
    // A null or blank value means "no precondition" server-side; these guard against reintroducing local
    // rejection. All write endpoints share the same Retrofit @Header path, so one resource is enough.

    @Test
    fun empty_if_match_is_sent_without_local_error_on_set_update_remove() {
        assertIfMatchReachesTheWire("")
    }

    @Test
    fun whitespace_if_match_is_sent_without_local_error_on_set_update_remove() {
        assertIfMatchReachesTheWire("  ")
    }

    @Test
    fun non_ascii_if_match_fails_locally_and_never_reaches_the_wire() {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody("""{"data":{"id":"c1"}}""")))

        assertThrows(PubNubException::class.java) {
            pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1, ifMatch = "“abc”").sync()
        }
        verify(0, anyRequestedFor(anyUrl()))
    }

    private fun assertIfMatchReachesTheWire(ifMatch: String) {
        stubFor(put(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody("""{"data":{"id":"c1"}}""")))
        stubFor(patch(urlPathEqualTo(itemPath)).willReturn(aResponse().withBody("""{"data":{"id":"c1"}}""")))
        stubFor(delete(urlPathEqualTo(itemPath)).willReturn(aResponse().withStatus(200)))

        pubnub.dataSync.setChannel(channelId = "c1", classVersion = 1, ifMatch = ifMatch).sync()
        pubnub.dataSync.updateChannel(channelId = "c1", operations = operations, ifMatch = ifMatch).sync()
        pubnub.dataSync.removeChannel(channelId = "c1", ifMatch = ifMatch).sync()

        // OkHttp trims whitespace-only values to "", and the server treats empty and absent alike (no
        // precondition), so accept either — but never a non-blank value (e.g. a blank silently defaulted to "*").
        val blankOrAbsent = equalTo("").or(absent())
        verify(1, putRequestedFor(urlPathEqualTo(itemPath)).withHeader("If-Match", blankOrAbsent))
        verify(1, patchRequestedFor(urlPathEqualTo(itemPath)).withHeader("If-Match", blankOrAbsent))
        verify(1, deleteRequestedFor(urlPathEqualTo(itemPath)).withHeader("If-Match", blankOrAbsent))
    }

    private fun assertRejected(
        expected: PubNubError,
        call: () -> Unit,
    ) {
        val e = assertThrows(PubNubException::class.java) { call() }
        assertEquals(expected, e.pubnubError)
        verify(0, anyRequestedFor(anyUrl()))
    }
}
