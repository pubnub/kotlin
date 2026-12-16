package com.pubnub.api.integration.datasync;

import com.pubnub.api.PubNubError;
import com.pubnub.api.PubNubException;
import com.pubnub.api.UserId;
import com.pubnub.api.integration.util.BaseIntegrationTest;
import com.pubnub.api.java.models.consumer.access_manager.v3.DataSyncGrant;
import com.pubnub.api.java.models.consumer.access_manager.v3.TokenGrant;
import com.pubnub.api.java.models.consumer.datasync.PNDataSyncClassLevel;
import com.pubnub.api.java.models.consumer.datasync.PNDataSyncSortField;
import com.pubnub.api.java.models.consumer.datasync.channel.PNDataSyncCreateChannelResult;
import com.pubnub.api.java.models.consumer.datasync.channel.PNDataSyncGetChannelResult;
import com.pubnub.api.java.models.consumer.datasync.channel.PNDataSyncGetChannelsResult;
import com.pubnub.api.java.models.consumer.datasync.channel.PNDataSyncSetChannelResult;
import com.pubnub.api.java.models.consumer.datasync.channel.PNDataSyncUpdateChannelResult;
import com.pubnub.api.java.models.consumer.datasync.entity.PNJsonPatchOperation;
import com.pubnub.api.models.consumer.datasync.DataSyncErrors;
import org.apache.commons.lang3.RandomStringUtils;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.pubnub.api.integration.datasync.DataSyncTestClasses.DS_ID_PREFIX;
import static com.pubnub.api.integration.datasync.DataSyncTestClasses.dsId;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Integration tests for the DataSync built-in Channel API. They run against the dedicated DataSync keyset
 * ({@code pamSubKeyDS} / {@code pamPubKeyDS} / {@code pamSecKeyDS}), which is shared with other SDKs, so every
 * channel id they create starts with {@link DataSyncTestClasses#DS_ID_PREFIX}.
 */
public class DataSyncChannelIntegrationTest extends BaseIntegrationTest {
    private final static int classVersion = 1;
    private final String channelId = dsId("channel");

    @Override
    protected boolean useDataSyncKeyset() {
        return true;
    }

    @Override
    protected void onBefore() {
        server = getServer();
    }

    @Test
    public void createGetAndDeleteChannel() throws PubNubException {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("username", "Alice");
        payload.put("email", "alice@example.com");

        // create (no className -> server defaults it to "Channel")
        final PNDataSyncCreateChannelResult createResult = server.dataSync().createChannel(classVersion)
                .channelId(channelId)
                .status("active")
                .payload(payload)
                .sync();

        try {
            assertNotNull(createResult);
            assertEquals(channelId, createResult.getData().getId());
            assertEquals(classVersion, createResult.getData().getClassVersion());
            // guards the @SerializedName mapping: wire `entityClass` -> `.getClassName()`
            assertEquals("Channel", createResult.getData().getClassName());
            assertNotNull(createResult.getData().getETag());
            // expiresAt is a required, server-computed field: proves the server always returns it
            assertFalse(createResult.getData().getExpiresAt().trim().isEmpty());
            assertEquals("Alice", createResult.getData().getPayload().get("username"));
            assertEquals("alice@example.com", createResult.getData().getPayload().get("email"));

            // create again with the same id -> 409 (create is create-only)
            try {
                server.dataSync().createChannel(classVersion)
                        .channelId(channelId)
                        .status("active")
                        .payload(payload)
                        .sync();
                fail("Expected a 409 when creating a channel with an existing id");
            } catch (PubNubException e) {
                assertEquals(409, e.getStatusCode());
                assertEquals(PubNubError.DATASYNC_CONFLICT, e.getPubnubError());
                assertEquals("DS-0301", DataSyncErrors.firstCode(e));
            }

            // get
            final PNDataSyncGetChannelResult getResult = server.dataSync().getChannel(channelId).sync();
            assertEquals(channelId, getResult.getData().getId());
            assertEquals("active", getResult.getData().getStatus());

            // delete
            server.dataSync().removeChannel(channelId).sync();

            // get after delete -> 404
            try {
                server.dataSync().getChannel(channelId).sync();
                fail("Expected a 404 after deleting the channel");
            } catch (PubNubException e) {
                assertEquals(404, e.getStatusCode());
                assertEquals(PubNubError.DATASYNC_NOT_FOUND, e.getPubnubError());
                assertEquals("DS-0100", DataSyncErrors.from(e).get(0).getCode());
            }
        } finally {
            // best-effort cleanup: the happy path already deleted the channel, so a 404 here is expected
            try {
                server.dataSync().removeChannel(channelId).sync();
            } catch (PubNubException ignored) {
                // already deleted
            }
        }
    }

    /**
     * Same create/get/getAll/patch/update/delete flow as {@link #createGetAllPatchUpdateAndDeleteChannel()}, but the
     * "server" (the only party holding the secretKey) mints scoped PAM tokens and the client authenticates with them.
     *
     * <p>PAM check: a DataSync Channel is authorized by the plain {@code channels} bucket;
     * {@link DataSyncGrant#channel(String)} keyed by the channelId writes its bits there.
     */
    @Test
    public void createGetAndDeleteUpdatePatchGetAllChannelsWithServerGrantedToken() throws PubNubException {
        final com.pubnub.api.java.PubNub client = getAuthorizedClient();
        final String authorizedUUID = client.getConfiguration().getUserId().getValue();

        final Map<String, Object> payload = new HashMap<>();
        payload.put("username", "Alice");
        payload.put("email", "alice@example.com");

        // create -> token scoped to `create` on this specific channel id
        grantAndAuthenticate(client, authorizedUUID, DataSyncGrant.channel(channelId).create());
        final PNDataSyncCreateChannelResult createResult = client.dataSync().createChannel(classVersion)
                .channelId(channelId)
                .status("active")
                .payload(payload)
                .sync();

        try {
            assertNotNull(createResult);
            assertEquals(channelId, createResult.getData().getId());
            assertEquals(classVersion, createResult.getData().getClassVersion());
            assertNotNull(createResult.getData().getETag());
            assertEquals("Alice", createResult.getData().getPayload().get("username"));

            // get -> token scoped to `get` on this specific channel
            grantAndAuthenticate(client, authorizedUUID, DataSyncGrant.channel(channelId).get());
            final PNDataSyncGetChannelResult getResult = client.dataSync().getChannel(channelId).sync();
            assertEquals(channelId, getResult.getData().getId());
            assertEquals("active", getResult.getData().getStatus());

            // getAll -> token scoped to `get` on this specific channel id
            grantAndAuthenticate(client, authorizedUUID, DataSyncGrant.channel(channelId).get());
            final PNDataSyncGetChannelsResult getAllResult = client.dataSync().getChannels()
                    .filterFast("id == \"" + channelId + "\"")
                    .limit(100)
                    .sync();
            assertNotNull(getAllResult);
            assertTrue(getAllResult.getData().stream().anyMatch(c -> channelId.equals(c.getId())));

            // patch -> token scoped to `update` on this specific channel (PATCH maps to `update`)
            grantAndAuthenticate(client, authorizedUUID, DataSyncGrant.channel(channelId).update());
            final List<PNJsonPatchOperation> operations = Collections.singletonList(
                    PNJsonPatchOperation.builder().op("replace").path("/status").value("inactive").build()
            );
            final PNDataSyncUpdateChannelResult patchResult = client.dataSync().updateChannel(channelId, operations)
                    .sync();
            assertEquals("inactive", patchResult.getData().getStatus());

            // update -> token scoped to `update` on this specific channel (PUT maps to `update`)
            grantAndAuthenticate(client, authorizedUUID, DataSyncGrant.channel(channelId).update());
            final Map<String, Object> newPayload = new HashMap<>();
            newPayload.put("username", "Bob");
            newPayload.put("email", "bob@example.com");
            final PNDataSyncSetChannelResult updateResult = client.dataSync().setChannel(channelId, classVersion)
                    .status("archived")
                    .payload(newPayload)
                    .sync();
            assertEquals("archived", updateResult.getData().getStatus());
            assertEquals("Bob", updateResult.getData().getPayload().get("username"));

            // delete -> token scoped to `delete` on this specific channel
            grantAndAuthenticate(client, authorizedUUID, DataSyncGrant.channel(channelId).delete());
            client.dataSync().removeChannel(channelId).sync();

            // get after delete -> 404 (re-grant `get` so we hit a 404 rather than a permission error)
            grantAndAuthenticate(client, authorizedUUID, DataSyncGrant.channel(channelId).get());
            try {
                client.dataSync().getChannel(channelId).sync();
                fail("Expected a 404 after deleting the channel");
            } catch (PubNubException e) {
                assertEquals(404, e.getStatusCode());
                assertEquals(PubNubError.DATASYNC_NOT_FOUND, e.getPubnubError());
            }
        } finally {
            // best-effort cleanup via `server` (holds the secretKey; the client's token may be scoped
            // to the wrong permission at failure time). The happy path already deleted the channel, so
            // a 404 here is expected.
            try {
                server.dataSync().removeChannel(channelId).sync();
            } catch (PubNubException ignored) {
                // already deleted
            }
        }
    }

    private void grantAndAuthenticate(com.pubnub.api.java.PubNub client, String authorizedUUID, TokenGrant... grants) throws PubNubException {
        final String token = server.grantToken(60)
                .authorizedUserId(new UserId(authorizedUUID))
                .grants(Arrays.asList(grants))
                .sync()
                .getToken();
        client.setToken(token);
    }

    @Test
    public void createWithServerGeneratedId() throws PubNubException {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("username", "Bob");

        final PNDataSyncCreateChannelResult createResult = server.dataSync().createChannel(classVersion)
                .payload(payload)
                .sync();

        final String generatedId = createResult.getData().getId();
        try {
            assertFalse(generatedId.trim().isEmpty());
        } finally {
            // cleanup
            server.dataSync().removeChannel(generatedId).sync();
        }
    }

    @Test
    public void createGetAllPatchUpdateAndDeleteChannel() throws PubNubException {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("username", "Alice");
        payload.put("email", "alice@example.com");
        payload.put("hobby", "poetry");

        // create
        server.dataSync().createChannel(classVersion)
                .channelId(channelId)
                .status("active")
                .payload(payload)
                .sync();

        try {
            // getAll -> the created channel is present (scoped by id: other SDKs' channels share the keyset,
            // so an unscoped first page of 100 need not contain it)
            final PNDataSyncGetChannelsResult getAllResult = server.dataSync().getChannels()
                    .filterFast("id == \"" + channelId + "\"")
                    .limit(100)
                    .sync();
            assertNotNull(getAllResult);
            assertTrue(getAllResult.getData().stream().anyMatch(c -> channelId.equals(c.getId())));

            // patch -> replace /status
            final List<PNJsonPatchOperation> operations = Collections.singletonList(
                    PNJsonPatchOperation.builder().op("replace").path("/status").value("inactive").build()
            );
            final PNDataSyncUpdateChannelResult patchResult = server.dataSync().updateChannel(channelId, operations)
                    .sync();
            assertEquals("inactive", patchResult.getData().getStatus());

            // get reflects the patched status
            assertEquals("inactive", server.dataSync().getChannel(channelId).sync().getData().getStatus());

            // update -> full replace of status + payload
            final Map<String, Object> newPayload = new HashMap<>();
            newPayload.put("username", "Bob");
            newPayload.put("email", "bob@example.com");
            final PNDataSyncSetChannelResult updateResult = server.dataSync().setChannel(channelId, classVersion)
                    .status("archived")
                    .payload(newPayload)
                    .sync();
            assertEquals("archived", updateResult.getData().getStatus());
            assertEquals("Bob", updateResult.getData().getPayload().get("username"));
            assertNotEquals(patchResult.getData().getETag(), updateResult.getData().getETag());

            // get reflects the full replacement: `hobby` was not re-sent, so it is gone rather than kept
            final PNDataSyncGetChannelResult afterUpdate = server.dataSync().getChannel(channelId).sync();
            assertEquals("archived", afterUpdate.getData().getStatus());
            assertEquals("Bob", afterUpdate.getData().getPayload().get("username"));
            assertFalse(afterUpdate.getData().getPayload().containsKey("hobby"));
            assertEquals(updateResult.getData().getETag(), afterUpdate.getData().getETag());
        } finally {
            server.dataSync().removeChannel(channelId).sync();
        }
    }

    @Test
    public void patchWithIfMatchAndStaleETagThrows412() throws PubNubException {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("username", "Alice");
        payload.put("email", "alice@example.com");

        // create
        final PNDataSyncCreateChannelResult createResult = server.dataSync().createChannel(classVersion)
                .channelId(channelId)
                .status("active")
                .payload(payload)
                .sync();

        try {
            final String originalETag = createResult.getData().getETag();
            assertNotNull(originalETag);

            // patch #1 with a matching ifMatch -> succeeds and bumps the eTag
            final List<PNJsonPatchOperation> inactiveOps = Collections.singletonList(
                    PNJsonPatchOperation.builder().op("replace").path("/status").value("inactive").build()
            );
            final PNDataSyncUpdateChannelResult patch1 = server.dataSync().updateChannel(channelId, inactiveOps)
                    .ifMatch(originalETag)
                    .sync();
            assertEquals("inactive", patch1.getData().getStatus());
            assertNotEquals(originalETag, patch1.getData().getETag());

            // patch #2 with the now-stale ifMatch -> 412 (optimistic concurrency conflict)
            final List<PNJsonPatchOperation> archivedOps = Collections.singletonList(
                    PNJsonPatchOperation.builder().op("replace").path("/status").value("archived").build()
            );
            try {
                server.dataSync().updateChannel(channelId, archivedOps)
                        .ifMatch(originalETag)
                        .sync();
                fail("Expected a 412 when patching with a stale ifMatch eTag");
            } catch (PubNubException e) {
                assertEquals(412, e.getStatusCode());
                assertEquals(PubNubError.DATASYNC_PRECONDITION_FAILED, e.getPubnubError());
            }
        } finally {
            server.dataSync().removeChannel(channelId).sync();
        }
    }

    @Test
    public void getAllWithFilterSortLimitAndCursor() throws PubNubException {
        // filter/sort operate on the payload properties the entity class marks as filterable. The built-in
        // `Channel` class declares `name` as filterable (like the built-in `User` class) -- `username` is a
        // *custom* class property and would be rejected with DS-0005 "Unknown field". Seed three channels with
        // a run-unique `name` so assertions stay isolated from any other channels; the names sort a < b < c.
        // `getChannels()` takes the typed builder args: `classLevel(PNDataSyncClassLevel)` (GLOBAL is the level
        // the built-in Channel class is defined at) and `sort(List<PNDataSyncSortField>)`, and returns a
        // non-null `next` (read `getCursor()`/`isHasNext()`).
        final String run = RandomStringUtils.random(8, "abcdefgh");
        final String nameA = "chan-" + run + "-a";
        final String nameB = "chan-" + run + "-b";
        final String nameC = "chan-" + run + "-c";
        final String namePrefix = "chan-" + run + "-";
        final String idA = DS_ID_PREFIX + "channel-" + run + "-a";
        final String idB = DS_ID_PREFIX + "channel-" + run + "-b";
        final String idC = DS_ID_PREFIX + "channel-" + run + "-c";

        createChannelWithNameAndEmail(idA, nameA, "alice@example.com");
        createChannelWithNameAndEmail(idB, nameB, "bob@example.com");
        createChannelWithNameAndEmail(idC, nameC, "carol@example.com");

        try {
            // filterFast -> exact name equality
            final PNDataSyncGetChannelsResult filtered = server.dataSync().getChannels()
                    .filterFast("name == \"" + nameA + "\"")
                    .sync();
            final List<String> filteredIds = filtered.getData().stream()
                    .map(c -> c.getId()).collect(Collectors.toList());
            assertEquals(Collections.singletonList(idA), filteredIds);

            // classLevel -> the built-in Channel class is defined at the Global level
            final PNDataSyncGetChannelsResult scoped = server.dataSync().getChannels()
                    .classLevel(PNDataSyncClassLevel.GLOBAL)
                    .filterFast("name == \"" + nameA + "\"")
                    .sync();
            assertEquals(Collections.singletonList(idA),
                    scoped.getData().stream().map(c -> c.getId()).collect(Collectors.toList()));

            // sort ascending (default direction)
            final PNDataSyncGetChannelsResult sortedAsc = server.dataSync().getChannels()
                    .filterFast("name LIKE \"" + namePrefix + "*\"")
                    .sort(Collections.singletonList(new PNDataSyncSortField("name")))
                    .sync();
            assertEquals(Arrays.asList(idA, idB, idC),
                    sortedAsc.getData().stream().map(c -> c.getId()).collect(Collectors.toList()));

            // sort descending
            final PNDataSyncGetChannelsResult sortedDesc = server.dataSync().getChannels()
                    .filterFast("name LIKE \"" + namePrefix + "*\"")
                    .sort(Collections.singletonList(new PNDataSyncSortField("name", false)))
                    .sync();
            assertEquals(Arrays.asList(idC, idB, idA),
                    sortedDesc.getData().stream().map(c -> c.getId()).collect(Collectors.toList()));

            // limit + cursor -> page one channel at a time; `next` is non-null
            final PNDataSyncGetChannelsResult firstPage = server.dataSync().getChannels()
                    .filterFast("name LIKE \"" + namePrefix + "*\"")
                    .sort(Collections.singletonList(new PNDataSyncSortField("name")))
                    .limit(1)
                    .sync();
            assertEquals(1, firstPage.getData().size());
            assertEquals(idA, firstPage.getData().get(0).getId());
            assertNotNull(firstPage.getNext());
            assertTrue("Expected more pages after the first", firstPage.getNext().isHasNext());
            assertNotNull(firstPage.getNext().getCursor());

            final PNDataSyncGetChannelsResult secondPage = server.dataSync().getChannels()
                    .filterFast("name LIKE \"" + namePrefix + "*\"")
                    .sort(Collections.singletonList(new PNDataSyncSortField("name")))
                    .limit(1)
                    .cursor(firstPage.getNext().getCursor())
                    .sync();
            assertEquals(1, secondPage.getData().size());
            assertEquals(idB, secondPage.getData().get(0).getId());
        } finally {
            server.dataSync().removeChannel(idA).sync();
            server.dataSync().removeChannel(idB).sync();
            server.dataSync().removeChannel(idC).sync();
        }
    }

    @Test
    public void createWithClassLevelGlobal() throws PubNubException {
        // classLevel is create-only (not accepted by setChannel). The default `Channel` class is defined at
        // the Global level, so creating with `classLevel(PNDataSyncClassLevel.GLOBAL)` exercises the typed
        // create-only builder setter end to end. (A create at a level where no `Channel` class is provisioned
        // would fail DS-0100 "Entity class definition not found".)
        final Map<String, Object> payload = new HashMap<>();
        payload.put("name", "Alice");
        final PNDataSyncCreateChannelResult createResult = server.dataSync().createChannel(classVersion)
                .channelId(channelId)
                .classLevel(PNDataSyncClassLevel.GLOBAL)
                .payload(payload)
                .sync();

        try {
            assertEquals(channelId, createResult.getData().getId());
            assertEquals(classVersion, createResult.getData().getClassVersion());
            // round-trips: the channel is fetchable after a class-level-scoped create
            assertEquals(channelId, server.dataSync().getChannel(channelId).sync().getData().getId());
        } finally {
            server.dataSync().removeChannel(channelId).sync();
        }
    }

    // --- setChannel is an upsert (PUT create-or-replace).

    @Test
    public void setCreatesAnAbsentChannelWith201ThenReplacesWith200() throws PubNubException {
        try {
            // first set on a fresh id -> creates the channel under the built-in Global `Channel` class
            final PNDataSyncSetChannelResult created = server.dataSync().setChannel(channelId, classVersion)
                    .classLevel(PNDataSyncClassLevel.GLOBAL)
                    .status("active")
                    .payload(namePayload("general"))
                    .sync();
            assertEquals(201, created.getStatus());

            final PNDataSyncGetChannelResult afterCreate = server.dataSync().getChannel(channelId).sync();
            assertEquals("Channel", afterCreate.getData().getClassName());
            assertEquals("general", afterCreate.getData().getPayload().get("name"));

            // second set on the now-existing id -> replaces it in full
            final PNDataSyncSetChannelResult replaced = server.dataSync().setChannel(channelId, classVersion)
                    .className("Channel")
                    .payload(namePayload("random"))
                    .sync();
            assertEquals(200, replaced.getStatus());

            final PNDataSyncGetChannelResult afterReplace = server.dataSync().getChannel(channelId).sync();
            assertEquals("Channel", afterReplace.getData().getClassName());
            assertEquals("random", afterReplace.getData().getPayload().get("name"));
        } finally {
            bestEffortRemoveChannel(channelId);
        }
    }

    @Test
    public void setWithWildcardIfMatchOnAbsentChannelThrows412AndCreatesNothing() throws PubNubException {
        try {
            server.dataSync().setChannel(channelId, classVersion)
                    .payload(namePayload("general"))
                    .ifMatch("*")
                    .sync();
            fail("Expected a 412 when setting an absent channel with ifMatch(\"*\")");
        } catch (PubNubException e) {
            assertEquals(412, e.getStatusCode());
            assertEquals(PubNubError.DATASYNC_PRECONDITION_FAILED, e.getPubnubError());
        }

        try {
            server.dataSync().getChannel(channelId).sync();
            fail("Expected a 404: the update-only set must not have created the channel");
        } catch (PubNubException e) {
            assertEquals(404, e.getStatusCode());
            assertEquals(PubNubError.DATASYNC_NOT_FOUND, e.getPubnubError());
        } finally {
            bestEffortRemoveChannel(channelId);
        }
    }

    @Test
    public void setWithMismatchedIdentityOnExistingChannelThrows400() throws PubNubException {
        final PNDataSyncCreateChannelResult createResult = server.dataSync().createChannel(classVersion)
                .channelId(channelId)
                .payload(namePayload("general"))
                .sync();
        // Tolerant because the separate status fix (datasync-status-sdk-bug.md) ships in the same release and merge
        // order is unknown; tighten to == 201 once it is merged.
        assertTrue("create status was " + createResult.getStatus(),
                createResult.getStatus() == 0 || createResult.getStatus() == 201);

        try {
            // the stored built-in `Channel` class is Global; asserting SubKey on replace is a mismatch
            server.dataSync().setChannel(channelId, classVersion)
                    .classLevel(PNDataSyncClassLevel.SUBKEY)
                    .payload(namePayload("random"))
                    .sync();
            fail("Expected a 400 when setting a channel with a mismatched classLevel");
        } catch (PubNubException e) {
            assertEquals(400, e.getStatusCode());
            assertEquals(PubNubError.DATASYNC_BAD_REQUEST, e.getPubnubError());
        }

        try {
            // the rejected set must leave the stored channel unchanged
            final PNDataSyncGetChannelResult getResult = server.dataSync().getChannel(channelId).sync();
            assertEquals("general", getResult.getData().getPayload().get("name"));
        } finally {
            bestEffortRemoveChannel(channelId);
        }
    }

    private static Map<String, Object> namePayload(String name) {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        return payload;
    }

    private void bestEffortRemoveChannel(String id) {
        try {
            server.dataSync().removeChannel(id).sync();
        } catch (PubNubException ignored) {
            // already deleted / never created
        }
    }

    private void createChannelWithNameAndEmail(String id, String name, String email) throws PubNubException {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("email", email);
        server.dataSync().createChannel(classVersion)
                .channelId(id)
                .status("active")
                .payload(payload)
                .sync();
    }
}
