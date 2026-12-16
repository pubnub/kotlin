package com.pubnub.test.integration

import com.pubnub.api.PubNubException
import com.pubnub.api.enums.PNStatusCategory
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNDataSyncSetEventType
import com.pubnub.api.models.consumer.pubsub.datasync.PNDeleteDataSyncMembershipEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNDeleteDataSyncRelationshipEventMessage
import com.pubnub.api.models.consumer.pubsub.datasync.PNSetDataSyncUserEventMessage
import com.pubnub.api.v2.callbacks.Result
import com.pubnub.api.v2.subscriptions.Subscription
import com.pubnub.kmp.PNFuture
import com.pubnub.kmp.createStatusListener
import com.pubnub.test.await
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.seconds

// Kept well under the JS runner's 20 s per-test limit, so a missing connection or event fails with a clear
// TimeoutCancellationException instead of Mocha's generic "Timeout of 20000ms exceeded".
private val CONNECT_TIMEOUT = 5.seconds
private val EVENT_TIMEOUT = 5.seconds

/**
 * End-to-end DataSync suite for the **JS** implementation (`jsTest` only): `DataSyncImpl.js.kt`, the npm param
 * builders and result mappers, value conversion, the D11 empty-value shim and realtime `onDataSync`, against real npm
 * `pubnub` and the real server. Skipped elsewhere (see [dataSyncE2ERunnable]): JVM is covered by the
 * `pubnub-kotlin-impl/src/integrationTest/.../dataSync/` suites, and iOS by its unit tests and the manual checklist.
 *
 * Uses the dedicated DataSync keyset (`Keys.pamSubKeyDS` / `pamPubKeyDS` / `pamSecKeyDS`; CI: the `SDK_DS_*`
 * secrets), the same one as the JVM DataSync integration tests. The keyset is shared with other SDKs, so classes come
 * from [DataSyncTestClasses] (`Jvm` prefix) and ids from [dsId] (`jvm-` prefix). Keyset prerequisites: DataSync
 * enabled; `JvmTestNode` / `JvmTestFriendship` provisioned by `scripts/datasync/create-classes.sh`; realtime event rules
 * for `User`, `Membership`, `JvmTestNode`, `JvmTestFriendship`.
 */
class DataSyncTest : BaseDataSyncIntegrationTest() {
    private val dataSync get() = pubnubDataSync.dataSync

    private suspend fun <T> PNFuture<T>.result(): Result<T> =
        suspendCancellableCoroutine { cont -> async { cont.resume(it) } }

    private suspend fun PNFuture<*>.failure(): PubNubException =
        result().exceptionOrNull() ?: fail("expected the call to fail")

    private suspend fun ignoring(block: suspend () -> Unit) {
        try {
            block()
        } catch (_: Throwable) {
        }
    }

    private suspend fun cleanup(vararg actions: suspend () -> Unit) {
        actions.forEach { ignoring(it) }
    }

    private fun Map<String, Any?>?.number(key: String): Number = assertIs<Number>(this?.get(key), "payload[$key]")

    // ---- CRUD per resource --------------------------------------------------------------------------------------

    @Test
    fun entityCrudCycle() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val id = dsId("entity")
        try {
            val created = dataSync.createEntity(
                DataSyncTestClasses.NODE,
                1,
                entityId = id,
                payload = mapOf("name" to "a", "count" to 5),
            ).await()
            assertEquals(201, created.status)
            assertEquals(DataSyncTestClasses.NODE, created.data.className)

            val read = dataSync.getEntity(id).await()
            assertEquals(5L, read.data.payload.number("count").toLong())

            val page = dataSync.getEntities(DataSyncTestClasses.NODE, filterFast = "id == \"$id\"", limit = 10).await()
            assertTrue(page.data.any { it.id == id })

            // ordered ops: `test` must run before `replace` (npm 14.0.1 would have sent `test` last)
            val updated = dataSync.updateEntity(
                id,
                listOf(PNJsonPatchOperation("test", "/payload/count", 5), PNJsonPatchOperation("replace", "/payload/count", 6)),
            ).await()
            assertEquals(6L, updated.data.payload.number("count").toLong())

            val replaced = dataSync.setEntity(id, 1, payload = mapOf("name" to "b"), className = DataSyncTestClasses.NODE).await()
            assertEquals(200, replaced.status)
            assertFalse(replaced.data.payload.orEmpty().containsKey("count"))

            assertEquals(200, dataSync.removeEntity(id).await().status)
            assertEquals(404, dataSync.getEntity(id).failure().statusCode)
        } finally {
            cleanup({ dataSync.removeEntity(id).await() })
        }
    }

    @Test
    fun userAndChannelCrudCycle() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val userId = dsId("user")
        val channelId = dsId("channel")
        try {
            assertEquals(201, dataSync.createUser(1, userId = userId, payload = mapOf("name" to "u")).await().status)
            assertEquals(userId, dataSync.getUser(userId).await().data.id)
            assertTrue(dataSync.getUsers(filterFast = "id == \"$userId\"").await().data.any { it.id == userId })
            val patchedUser = dataSync.updateUser(userId, listOf(PNJsonPatchOperation("add", "/payload/nick", "n"))).await()
            assertEquals("n", patchedUser.data.payload?.get("nick"))
            assertEquals(200, dataSync.setUser(userId, 1, payload = mapOf("name" to "u2")).await().status)

            assertEquals(201, dataSync.createChannel(1, channelId = channelId, payload = mapOf("name" to "c")).await().status)
            assertEquals(channelId, dataSync.getChannel(channelId).await().data.id)
            assertTrue(dataSync.getChannels(filterFast = "id == \"$channelId\"").await().data.any { it.id == channelId })
            dataSync.updateChannel(channelId, listOf(PNJsonPatchOperation("add", "/payload/topic", "t"))).await()
            assertEquals(200, dataSync.setChannel(channelId, 1, payload = mapOf("name" to "c2")).await().status)

            assertEquals(200, dataSync.removeUser(userId).await().status)
            assertEquals(200, dataSync.removeChannel(channelId).await().status)
        } finally {
            cleanup({ dataSync.removeUser(userId).await() }, { dataSync.removeChannel(channelId).await() })
        }
    }

    // Membership and relationship cycles are separate tests: together they exceed Mocha's 20 s per-test cap on JS.
    @Test
    fun membershipCrudCycle() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val userId = dsId("user")
        val channelId = dsId("channel")
        val membershipId = dsId("membership")
        try {
            dataSync.createUser(1, userId = userId).await()
            dataSync.createChannel(1, channelId = channelId).await()

            // created with a payload: a JSON Patch `add /payload/x` needs `/payload` to exist (else 400 DS-0006)
            val membership = dataSync.createMembership(
                channelId,
                userId,
                1,
                membershipId = membershipId,
                payload = mapOf("role" to "member"),
            ).await()
            assertEquals(201, membership.status)
            assertEquals(userId, dataSync.getMembership(membershipId).await().data.userId)
            assertTrue(dataSync.getMemberships(userId = userId).await().data.any { it.id == membershipId })
            dataSync.updateMembership(membershipId, listOf(PNJsonPatchOperation("add", "/payload/role", "r"))).await()
            // replace without participant ids (optional on every target)
            assertEquals(200, dataSync.setMembership(membershipId, 1, payload = mapOf("role" to "r2")).await().status)
            assertEquals(
                200,
                dataSync.setMembership(membershipId, 1, channelId = channelId, userId = userId).await().status
            )
            assertEquals(200, dataSync.removeMembership(membershipId).await().status)
        } finally {
            // the membership is gone already on success; removing the user/channel soft-cascades it otherwise
            cleanup({ dataSync.removeUser(userId).await() }, { dataSync.removeChannel(channelId).await() })
        }
    }

    @Test
    fun relationshipCrudCycle() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val nodeA = dsId("nodeA")
        val nodeB = dsId("nodeB")
        val relationshipId = dsId("relationship")
        try {
            dataSync.createEntity(DataSyncTestClasses.NODE, 1, entityId = nodeA).await()
            dataSync.createEntity(DataSyncTestClasses.NODE, 1, entityId = nodeB).await()

            val relationship = dataSync.createRelationship(
                nodeA,
                nodeB,
                DataSyncTestClasses.FRIENDSHIP,
                1,
                relationshipId = relationshipId,
                payload = mapOf("role" to "friend"),
            ).await()
            assertEquals(201, relationship.status)
            assertEquals(nodeB, dataSync.getRelationship(relationshipId).await().data.entityBId)
            assertTrue(
                dataSync.getRelationships(DataSyncTestClasses.FRIENDSHIP, entityAId = nodeA).await().data.any { it.id == relationshipId }
            )
            dataSync.updateRelationship(relationshipId, listOf(PNJsonPatchOperation("add", "/payload/role", "r"))).await()
            assertEquals(200, dataSync.setRelationship(relationshipId, 1, payload = mapOf("role" to "r2")).await().status)
            assertEquals(
                200,
                dataSync.setRelationship(
                    relationshipId,
                    1,
                    entityAId = nodeA,
                    entityBId = nodeB,
                    className = DataSyncTestClasses.FRIENDSHIP,
                ).await().status
            )
            assertEquals(200, dataSync.removeRelationship(relationshipId).await().status)
        } finally {
            cleanup(
                { dataSync.removeRelationship(relationshipId).await() },
                { dataSync.removeEntity(nodeA).await() },
                { dataSync.removeEntity(nodeB).await() },
            )
        }
    }

    // ---- value fidelity -----------------------------------------------------------------------------------------

    @Test
    fun nestedPayloadRoundTripsAndNullMapValuesAreOmitted() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val id = dsId("entity")
        try {
            val payload = mapOf(
                "tags" to listOf("a"),
                "address" to mapOf("city" to "X"),
                "count" to 5,
                "flag" to true,
                "middle" to null,
            )
            dataSync.createEntity(DataSyncTestClasses.NODE, 1, entityId = id, payload = payload).await()
            val read = assertNotNull(dataSync.getEntity(id).await().data.payload)
            assertIs<List<*>>(read["tags"])
            assertEquals("X", assertIs<Map<*, *>>(read["address"])["city"])
            assertEquals(5L, read.number("count").toLong())
            assertEquals(true, read["flag"])
            assertFalse("middle" in read, "null map values are omitted on write (D13)")
        } finally {
            cleanup({ dataSync.removeEntity(id).await() })
        }
    }

    @Test
    fun nullPatchValue() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val id = dsId("entity")
        try {
            dataSync.createEntity(DataSyncTestClasses.NODE, 1, entityId = id, payload = mapOf("x" to 1, "middle" to "m")).await()
            val ops = listOf(PNJsonPatchOperation("replace", "/payload/x", null), PNJsonPatchOperation("add", "/payload/y", "v"))
            // JS sends `"value": null`; the server applies every op
            val payload = assertNotNull(dataSync.updateEntity(id, ops).await().data.payload)
            assertTrue(payload.containsKey("x"))
            assertNull(payload["x"])
            assertEquals("v", payload["y"])

            // a stored JSON null reads back as Kotlin null with the key present
            dataSync.updateEntity(id, listOf(PNJsonPatchOperation("replace", "/payload/middle", null))).await()
            val read = assertNotNull(dataSync.getEntity(id).await().data.payload)
            assertTrue(read.containsKey("middle"))
            assertNull(read["middle"])
        } finally {
            cleanup({ dataSync.removeEntity(id).await() })
        }
    }

    @Test
    fun longAboveSafeIntegerRange() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val id = dsId("entity")
        try {
            // rejected before I/O: JS can't send it exactly
            val e = dataSync.createEntity(
                DataSyncTestClasses.NODE,
                1,
                entityId = id,
                payload = mapOf("n" to 9_007_199_254_740_993L),
            ).failure()
            assertEquals(0, e.statusCode)
            assertIs<IllegalArgumentException>(e.cause)
        } finally {
            cleanup({ dataSync.removeEntity(id).await() })
        }
    }

    // ---- D11 pins (only meaningful on JS) -----------------------------------------------------------------------

    @Test
    fun falsyQueryValuesReachTheServer() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        assertEquals(400, dataSync.getUsers(limit = 0).failure().statusCode)
        assertEquals(400, dataSync.getUsers(filter = "", filterFast = "name == \"x\"").failure().statusCode)
        dataSync.getUsers(filter = "").await()
        dataSync.getUsers(cursor = "").await()
    }

    // ---- upstream pins (npm 14.1.0) + D3 server-behaviour pin ---------------------------------------------------

    @Test
    fun setUpsertsCreateThenReplaceWithTimestamps() = runTest(timeout = 120.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val entityId = dsId("entity")
        val userId = dsId("user")
        val channelId = dsId("channel")
        val membershipId = dsId("membership")
        val nodeA = dsId("nodeA")
        val nodeB = dsId("nodeB")
        val relationshipId = dsId("relationship")
        try {
            suspend fun pin(name: String, set: suspend () -> Triple<Int, String, String>) {
                val (createStatus, createdAt, updatedAt) = set()
                assertEquals(201, createStatus, "$name: set on a new id creates")
                assertEquals(createdAt, updatedAt, "$name: createdAt == updatedAt on create (Apple D3 inference)")
                withContext(Dispatchers.Default) { delay(50) }
                val (replaceStatus, createdAt2, updatedAt2) = set()
                assertEquals(200, replaceStatus, "$name: set on an existing id replaces")
                assertEquals(createdAt, createdAt2, "$name: createdAt unchanged on replace")
                assertTrue(updatedAt2 > createdAt2, "$name: updatedAt > createdAt after replace ($updatedAt2 vs $createdAt2)")
            }

            pin("entity") {
                dataSync.setEntity(entityId, 1, className = DataSyncTestClasses.NODE).await()
                    .let { Triple(it.status, it.data.createdAt, it.data.updatedAt) }
            }
            pin("user") {
                dataSync.setUser(userId, 1, className = null).await().let { Triple(it.status, it.data.createdAt, it.data.updatedAt) }
            }
            pin("channel") {
                dataSync.setChannel(channelId, 1).await().let { Triple(it.status, it.data.createdAt, it.data.updatedAt) }
            }
            pin("membership") {
                dataSync.setMembership(membershipId, 1, channelId = channelId, userId = userId).await()
                    .let { Triple(it.status, it.data.createdAt, it.data.updatedAt) }
            }
            dataSync.createEntity(DataSyncTestClasses.NODE, 1, entityId = nodeA).await()
            dataSync.createEntity(DataSyncTestClasses.NODE, 1, entityId = nodeB).await()
            pin("relationship") {
                dataSync.setRelationship(
                    relationshipId,
                    1,
                    entityAId = nodeA,
                    entityBId = nodeB,
                    className = DataSyncTestClasses.FRIENDSHIP,
                ).await().let { Triple(it.status, it.data.createdAt, it.data.updatedAt) }
            }

            // a mismatched className on replace reaches the server (identity assertion)
            assertEquals(400, dataSync.setEntity(entityId, 1, className = DataSyncTestClasses.FRIENDSHIP).failure().statusCode)
        } finally {
            cleanup(
                { dataSync.removeRelationship(relationshipId).await() },
                { dataSync.removeMembership(membershipId).await() },
                { dataSync.removeEntity(entityId).await() },
                { dataSync.removeUser(userId).await() },
                { dataSync.removeChannel(channelId).await() },
                { dataSync.removeEntity(nodeA).await() },
                { dataSync.removeEntity(nodeB).await() },
            )
        }
    }

    @Test
    fun omittedLimitAndEmptyFiltersMatchJvm() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        assertEquals(20, dataSync.getUsers(limit = null).await().next.limit)
        // a blank class name is sent and rejected (400 DS-0004, same as JVM's DataSyncBlankValueIntegrationTest)
        assertEquals(400, dataSync.getUsers(className = "").failure().statusCode)
        // a blank participant id is sent as a filter that matches nothing (not dropped into an unfiltered list)
        assertTrue(dataSync.getMemberships(userId = "").await().data.isEmpty())
        assertTrue(dataSync.getMemberships(channelId = "").await().data.isEmpty())
        assertTrue(dataSync.getRelationships(DataSyncTestClasses.FRIENDSHIP, entityAId = "").await().data.isEmpty())
        assertTrue(dataSync.getRelationships(DataSyncTestClasses.FRIENDSHIP, entityBId = "").await().data.isEmpty())
    }

    // ---- realtime -----------------------------------------------------------------------------------------------

    private suspend fun subscribeAndAwait(subscription: Subscription, channel: String, events: Channel<PNDataSyncEventMessage>) {
        val connected = CompletableDeferred<Unit>()
        val statusListener = createStatusListener(pubnubDataSync) { _, status ->
            if ((
                    status.category == PNStatusCategory.PNConnectedCategory ||
                        status.category == PNStatusCategory.PNSubscriptionChanged
                ) &&
                status.affectedChannels.contains(channel)
            ) {
                connected.complete(Unit)
            }
        }
        pubnubDataSync.addListener(statusListener)
        subscription.onDataSync = { events.trySend(it.extractedMessage) }
        subscription.subscribe()
        withContext(Dispatchers.Default) {
            withTimeout(CONNECT_TIMEOUT) { connected.await() }
            delay(1000)
        }
        pubnubDataSync.removeListener(statusListener)
        assertTrue(channel in pubnubDataSync.getSubscribedChannels())
    }

    private suspend inline fun <reified T : PNDataSyncEventMessage> Channel<PNDataSyncEventMessage>.awaitLeaf(
        crossinline predicate: (T) -> Boolean,
    ): T = withContext(Dispatchers.Default) {
        withTimeout(EVENT_TIMEOUT) {
            var found: T? = null
            while (found == null) {
                val next = receive()
                if (next is T && predicate(next)) {
                    found = next
                }
            }
            found
        }
    }

    @Test
    fun handleSubscriptionDeliversSetEvents() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val userId = dsId("user")
        val events = Channel<PNDataSyncEventMessage>(Channel.UNLIMITED)
        var timetoken = 0L
        val subscription = pubnubDataSync.dataSyncUser(userId).subscription()
        try {
            val connected = CompletableDeferred<Unit>()
            val statusListener = createStatusListener(pubnubDataSync) { _, status ->
                if (status.category == PNStatusCategory.PNConnectedCategory || status.category == PNStatusCategory.PNSubscriptionChanged) {
                    connected.complete(Unit)
                }
            }
            pubnubDataSync.addListener(statusListener)
            subscription.onDataSync = {
                timetoken = it.timetoken ?: 0L
                events.trySend(it.extractedMessage)
            }
            subscription.subscribe()
            withContext(Dispatchers.Default) {
                withTimeout(CONNECT_TIMEOUT) { connected.await() }
                delay(1000)
            }
            assertTrue(userId in pubnubDataSync.getSubscribedChannels())

            dataSync.createUser(1, userId = userId).await()
            val leaf = events.awaitLeaf<PNSetDataSyncUserEventMessage> { it.data.id == userId }
            assertEquals(PNDataSyncSetEventType.CREATE, leaf.event)
            assertTrue(timetoken > 0)
        } finally {
            subscription.unsubscribe()
            cleanup({ dataSync.removeUser(userId).await() })
        }
    }

    // The JS test runner (Mocha) stops every test after 20 s (`PubNubKotlinMultiplatformPlugin`), whatever `runTest`'s
    // timeout says, so the delete-event checks are split into one test per relationship kind, one subscription each.

    @Test
    fun membershipDeleteEventsCarryParticipantIdsForDirectAndCascadeRemoves() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val userId = dsId("user")
        val channelId = dsId("channel")
        val directMembership = dsId("membership")
        val cascadeMembership = dsId("membership")
        val channelEvents = Channel<PNDataSyncEventMessage>(Channel.UNLIMITED)
        val channelSubscription = pubnubDataSync.dataSyncChannel(channelId).subscription()
        try {
            dataSync.createUser(1, userId = userId).await()
            dataSync.createChannel(1, channelId = channelId).await()
            subscribeAndAwait(channelSubscription, channelId, channelEvents)

            // direct remove, then cascade through removeUser
            dataSync.createMembership(channelId, userId, 1, membershipId = directMembership).await()
            dataSync.removeMembership(directMembership).await()
            channelEvents.awaitLeaf<PNDeleteDataSyncMembershipEventMessage> { it.id == directMembership }.let {
                assertEquals(channelId, it.channelId)
                assertEquals(userId, it.userId)
            }
            dataSync.createMembership(channelId, userId, 1, membershipId = cascadeMembership).await()
            dataSync.removeUser(userId).await()
            channelEvents.awaitLeaf<PNDeleteDataSyncMembershipEventMessage> { it.id == cascadeMembership }.let {
                assertEquals(channelId, it.channelId)
                assertEquals(userId, it.userId)
            }
        } finally {
            channelSubscription.unsubscribe()
            cleanup({ dataSync.removeUser(userId).await() }, { dataSync.removeChannel(channelId).await() })
        }
    }

    @Test
    fun relationshipDeleteEventsCarryParticipantIdsForDirectAndCascadeRemoves() = runTest(timeout = 60.seconds) {
        if (!dataSyncE2ERunnable()) {
            return@runTest
        }
        val nodeA = dsId("nodeA")
        val nodeB = dsId("nodeB")
        val directRelationship = dsId("relationship")
        val cascadeRelationship = dsId("relationship")
        val nodeEvents = Channel<PNDataSyncEventMessage>(Channel.UNLIMITED)
        val nodeSubscription = pubnubDataSync.dataSyncEntity(nodeA).subscription()
        try {
            dataSync.createEntity(DataSyncTestClasses.NODE, 1, entityId = nodeA).await()
            dataSync.createEntity(DataSyncTestClasses.NODE, 1, entityId = nodeB).await()
            subscribeAndAwait(nodeSubscription, nodeA, nodeEvents)

            // direct remove, then cascade through removeEntity(nodeB)
            dataSync.createRelationship(nodeA, nodeB, DataSyncTestClasses.FRIENDSHIP, 1, relationshipId = directRelationship).await()
            dataSync.removeRelationship(directRelationship).await()
            nodeEvents.awaitLeaf<PNDeleteDataSyncRelationshipEventMessage> { it.id == directRelationship }.let {
                assertEquals(nodeA, it.entityAId)
                assertEquals(nodeB, it.entityBId)
            }
            dataSync.createRelationship(nodeA, nodeB, DataSyncTestClasses.FRIENDSHIP, 1, relationshipId = cascadeRelationship).await()
            dataSync.removeEntity(nodeB).await()
            nodeEvents.awaitLeaf<PNDeleteDataSyncRelationshipEventMessage> { it.id == cascadeRelationship }.let {
                assertEquals(nodeA, it.entityAId)
                assertEquals(nodeB, it.entityBId)
            }
        } finally {
            nodeSubscription.unsubscribe()
            cleanup({ dataSync.removeEntity(nodeA).await() }, { dataSync.removeEntity(nodeB).await() })
        }
    }
}
