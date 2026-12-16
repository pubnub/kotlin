package com.pubnub.api.integration.dataSync

import com.pubnub.api.PubNubError
import com.pubnub.api.PubNubException
import com.pubnub.api.integration.BaseIntegrationTest
import com.pubnub.api.models.consumer.datasync.dataSyncErrorCode
import org.junit.Assert
import org.junit.Test

/**
 * The SDK does not check DataSync class names or body/query ids for blank values: it relies on the server to reject
 * them. These tests pin that the server does, with HTTP 400 / DS-0004, one call per kind of value. If one fails, the
 * server stopped validating that value and the SDK would let a blank value through silently.
 *
 * Path ids (`setUser(userId = "")` etc.) are still checked locally and are not covered here.
 */
class DataSyncBlankValueIntegrationTest : BaseIntegrationTest() {
    override fun useDataSyncKeyset() = true

    private val classVersion = 1

    private fun randomId(prefix: String) = dsId(prefix)

    private fun assertRejectedWithDs0004(
        description: String,
        call: () -> Unit,
    ) {
        try {
            call()
            Assert.fail("Expected HTTP 400 / DS-0004 for $description, but the call succeeded")
        } catch (e: PubNubException) {
            Assert.assertEquals("HTTP status for $description", 400, e.statusCode)
            Assert.assertEquals("PubNubError for $description", PubNubError.DATASYNC_BAD_REQUEST, e.pubnubError)
            Assert.assertEquals("DataSync error code for $description", "DS-0004", e.dataSyncErrorCode())
        }
    }

    // --- optional class name, list query (`entity_class=`)

    @Test
    fun getUsers_blank_className_is_rejected_by_server() {
        assertRejectedWithDs0004("getUsers(className = \"\")") {
            server.dataSync.getUsers(className = "").sync()
        }
    }

    @Test
    fun getChannels_blank_className_is_rejected_by_server() {
        assertRejectedWithDs0004("getChannels(className = \"\")") {
            server.dataSync.getChannels(className = "").sync()
        }
    }

    // --- optional class name, request body

    @Test
    fun setUser_blank_className_is_rejected_by_server() {
        assertRejectedWithDs0004("setUser(className = \"\")") {
            server.dataSync.setUser(userId = randomId("user"), classVersion = classVersion, className = "").sync()
        }
    }

    // --- required class name

    @Test
    fun getEntities_blank_className_is_rejected_by_server() {
        assertRejectedWithDs0004("getEntities(className = \"\")") {
            server.dataSync.getEntities(className = "").sync()
        }
    }

    @Test
    fun getRelationships_blank_className_is_rejected_by_server() {
        assertRejectedWithDs0004("getRelationships(className = \"\")") {
            server.dataSync.getRelationships(className = "").sync()
        }
    }

    @Test
    fun createEntity_blank_className_is_rejected_by_server() {
        assertRejectedWithDs0004("createEntity(className = \"\")") {
            server.dataSync.createEntity(className = "", classVersion = classVersion).sync()
        }
    }

    @Test
    fun createEntity_whitespace_className_is_rejected_by_server() {
        // The removed local check used isBlank(), so whitespace-only values were rejected too. Pins that the
        // server rejects " " in a request body, not only "".
        assertRejectedWithDs0004("createEntity(className = \" \")") {
            server.dataSync.createEntity(className = " ", classVersion = classVersion).sync()
        }
    }

    @Test
    fun createRelationship_blank_className_is_rejected_by_server() {
        assertRejectedWithDs0004("createRelationship(className = \"\")") {
            server.dataSync.createRelationship(
                entityAId = randomId("node-a"),
                entityBId = randomId("node-b"),
                className = "",
                classVersion = classVersion,
            ).sync()
        }
    }

    // --- required participant ids on create*

    @Test
    fun createMembership_blank_channelId_is_rejected_by_server() {
        assertRejectedWithDs0004("createMembership(channelId = \"\")") {
            server.dataSync.createMembership(
                channelId = "",
                userId = randomId("user"),
                classVersion = classVersion,
            ).sync()
        }
    }

    @Test
    fun createRelationship_blank_entityBId_is_rejected_by_server() {
        assertRejectedWithDs0004("createRelationship(entityBId = \"\")") {
            server.dataSync.createRelationship(
                entityAId = randomId("node-a"),
                entityBId = "",
                className = DataSyncTestClasses.FRIENDSHIP,
                classVersion = classVersion,
            ).sync()
        }
    }

    // --- optional participant ids on set* upserts

    @Test
    fun setMembership_blank_userId_is_rejected_by_server() {
        assertRejectedWithDs0004("setMembership(userId = \"\")") {
            server.dataSync.setMembership(
                membershipId = randomId("membership"),
                classVersion = classVersion,
                channelId = randomId("channel"),
                userId = "",
            ).sync()
        }
    }

    @Test
    fun setRelationship_blank_entityAId_is_rejected_by_server() {
        assertRejectedWithDs0004("setRelationship(entityAId = \"\")") {
            server.dataSync.setRelationship(
                relationshipId = randomId("relationship"),
                classVersion = classVersion,
                entityAId = "",
                entityBId = randomId("node-b"),
                className = DataSyncTestClasses.FRIENDSHIP,
            ).sync()
        }
    }
}
