# DataSync integration-test class provisioning

The DataSync integration tests reference custom **`JvmTest*` classes** by name (`JvmTestNode`,
`JvmTestUser`, `JvmTestFriendship`, `JvmTestOwnership`, `JvmTestSubUser`, `JvmTestSubChannel`). There is **no SDK method to create classes** —
the SDK only creates *instances* (entities, relationships, memberships) that reference a class
by name. The classes themselves must exist on the keyset beforehand, provisioned out-of-band via
the **direct class-management REST API** (the admin/metadata plane). These scripts do that.

| Script              | What it does                                                        |
|---------------------|---------------------------------------------------------------------|
| `create-classes.sh` | Registers the six `JvmTest*` classes (POST each version).           |
| `delete-classes.sh` | Removes the six `JvmTest*` classes (DELETE each; 404 = already gone). |
| `shared.sh`         | Shared helpers and `CLASS_PREFIX` (not runnable on its own).        |

## Shared keyset and the `Jvm` / `jvm-` prefixes

The tests run on a **dedicated DataSync keyset that is shared with other SDKs** (Swift, JS, …). To tell this
repo's (Java + Kotlin, including its JS KMP suite) data apart from theirs:

- every custom class name starts with **`Jvm`** — `CLASS_PREFIX` in `shared.sh`, mirrored by `DataSyncTestClasses`
  in each test suite (keep them in sync);
- every instance id the tests create starts with **`jvm-`** (`dsId(kind)` → `jvm-<kind>-<random>`). This is the only
  marker on built-in `User` / `Channel` / `Membership` rows, whose class names are reserved and can't be prefixed.

Keys: locally `pamSubKeyDS` / `pamPubKeyDS` / `pamSecKeyDS` in `test.properties` (see `test-example.properties`);
on CI the `SDK_DS_SUB_KEY` / `SDK_DS_PUB_KEY` / `SDK_DS_SECRET_KEY` secrets.

## The six classes

| Class            | Kind         | Cardinality  | Custom properties                                                            |
|------------------|--------------|--------------|------------------------------------------------------------------------------|
| `JvmTestNode` v1    | entity       | —            | none (generic; used for both ends of every relationship)                     |
| `JvmTestUser` v1    | entity       | —            | `username` (full), `email` (simple, **admin-only** projection), `status` (simple), `signupDate` (date, simple) |
| `JvmTestFriendship` v1 | relationship | many-to-many | `status` (full), `secret` (simple, **admin-only** projection); sides `JvmTestNode`↔`JvmTestNode` |
| `JvmTestOwnership` v1  | relationship | one-to-one   | none; sides `JvmTestNode`↔`JvmTestNode` (only exists to make DS-0801 reachable)  |
| `JvmTestSubUser` v1    | entity, `extends: User v1`    | — | `email` (simple); inherits `name`/`type` (full) from `User`       |
| `JvmTestSubChannel` v1 | entity, `extends: Channel v1` | — | `topic` (simple); inherits `name`/`type` (full) from `Channel`    |

The two subclasses are registered at the **SubKey** level (a subclass is always SubKey; the parent
is resolved from the sub-key or the Global space). `getUsers`/`getChannels` with no class, or with
`User`/`Channel`, return the whole family including subclass instances; scoping to the subclass name
returns only its instances, and only then is its own property (`email`/`topic`) filterable.

**Not provisioned:** `User`/`Channel` are built-in **Global** classes (the names are reserved —
DS-0907) and `Membership` is not a class here (it is a MANY_TO_MANY relationship). The scripts only
ever address the `JvmTest*` names above.

Delete order matters: a class that still has subclasses can't be deleted (409 DS-0905), so
`delete-classes.sh` removes the subclasses first. Deleting a class orphans its instances (404 on read,
and they can no longer be removed), so clean up IT data before deleting.

Subclass **realtime events are off by default**: event rules are per exact class and are not
inherited from `User`/`Channel`. The scripts do not enable them, so there are no subclass realtime ITs.

## Usage

```bash
# create (idempotent-ish: a 409 means the version already exists — delete first to change a schema)
SDK_DS_META_BASE=<admin-host> DS_ADMIN_VERSION=<yyyy-mm-dd> \
  SDK_DS_API_KEY=<admin-api-key> SDK_DS_SUB_KEY=<sub-key> ./create-classes.sh

# remove (404s are fine)
SDK_DS_META_BASE=<admin-host> DS_ADMIN_VERSION=<yyyy-mm-dd> \
  SDK_DS_API_KEY=<admin-api-key> SDK_DS_SUB_KEY=<sub-key> ./delete-classes.sh
```

Requires `curl` and `jq`. Either script exits non-zero if any request returned an unexpected
status.

### Environment

| Variable            | Required | Meaning                                                                 |
|---------------------|----------|-------------------------------------------------------------------------|
| `SDK_DS_API_KEY`    | yes      | **Admin API key** (admin/console credential). NOT a PAM key/token/secret; sent verbatim as `Authorization`, unsigned. |
| `SDK_DS_SUB_KEY`    | yes      | Subscribe key the classes are registered under — the DataSync keyset (same name as the CI secret). |
| `DS_ADMIN_VERSION`  | yes      | `Pubnub-Version` header sent with every request (e.g. `2026-09-03`).    |
| `SDK_DS_META_BASE`  | yes      | Metadata (admin plane) base URL, e.g. `https://<admin-host>`. Local dev typically `http://localhost:8090`. |

`SDK_DS_META_BASE` must point at the admin host of the environment where the integration tests run;
provision the classes on the same keyset the ITs use (`SDK_DS_SUB_KEY`). Keep the host and credentials
out of source — set them via your git-ignored `test.properties` or your shell environment.

## After provisioning: realtime event rules (Portal)

The scripts don't create event rules. Enable realtime publishes of state changes in the Portal for
`User`, `Membership`, `JvmTestNode`, `JvmTestFriendship` and `JvmTestUser` — without them the realtime
subscribe tests time out waiting for events.

## Eventual-consistency note for `full` / `filter` tests

Properties declared `filtering: "full"` (here `JvmTestUser.username` and `JvmTestFriendship.status`) are
indexed into **OpenSearch**, which backs the SDK's `filter` param and is **eventually consistent**.
There is a write-to-index delay between a successful write and when a record becomes visible to a
`filter` query, so **tests asserting on `filter` must poll/await with a bounded retry** — an
immediate read will flake.

`filtering: "simple"` properties (`email`, `status`, `signupDate`, and `JvmTestFriendship.secret`) are Postgres-backed, powering
the strongly-consistent `filterFast` (+ `sort`) param — those reads are immediate.
