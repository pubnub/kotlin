# AGENTS.md

Guidance for AI coding agents working in this repository, and the single source of truth for guidance shared by all agents. Agents that read `AGENTS.md` (Cursor, Codex and others) load it directly; `CLAUDE.md` imports it for Claude Code. Put guidance that applies to every agent here, and keep only Claude Code-specific notes in `CLAUDE.md`.

Shared review rules (tone, path filters, path-specific rules) live in `.claude/review-rules.md`.

## Build & test

Java 21 is required to drive the build (CI uses Zulu 21). Produced libraries target JVM 8 via `jvmToolchain(8)`.

Common Gradle tasks:

- `./gradlew check` — unit tests plus static analysis (ktlint, detekt, Checkstyle, SpotBugs) across all modules; does **not** include `integrationTest`. CI splits it: `run-tests.yml` runs `check` with the analysis tasks excluded (`-x`), `run-validations.yml` runs them separately
- `./gradlew test` — JVM unit tests
- `./gradlew integrationTest` — runs integration tests in **both** SDKs against real PubNub (see "Test credentials" below). The Kotlin and Java SDKs maintain **separate, parallel** integration test suites:
  - Kotlin: `pubnub-kotlin/pubnub-kotlin-impl/src/integrationTest/kotlin/` → `./gradlew :pubnub-kotlin:pubnub-kotlin-impl:integrationTest`
  - Java (GSON): `pubnub-gson/pubnub-gson-impl/src/integrationTest/java/` → `./gradlew :pubnub-gson:pubnub-gson-impl:integrationTest`
  - When changing shared internals in `pubnub-kotlin-impl`, run both — the Java suite exercises the same code through the GSON delegation layer.
- `./gradlew ktlintFormat` / `./gradlew ktlintCheck` — apply / verify Kotlin formatting
- `./gradlew publishAllPublicationsToRepoRepository -PRELEASE_SIGNING_ENABLED=false` — local publish; same task CI uses to validate the build is releasable
- `./gradlew :module-path:test --tests "com.pubnub.foo.BarTest"` — run a single test class
- `./gradlew :pubnub-kotlin:pubnub-kotlin-impl:test --tests "com.pubnub.foo.BarTest.specificMethod"` — run one test method

### Acceptance / Cucumber tests

These run from `pubnub-kotlin-impl` and consume external feature files from a `sdk-specifications` repo:

```bash
./gradlew cucumber --tests RunMainCucumberTest -Dcucumber.features="../../sdk-specifications/features/"
# Beta suite (allowed to fail in CI):
./gradlew cucumber --tests RunBetaCucumberTest -Dcucumber.features="../../sdk-specifications/features/"
```

The CI workflow symlinks `sdk-specifications` into `pubnub-kotlin/pubnub-kotlin-impl/src/test/resources/`. Locally, point `-Dcucumber.features=` at your checkout.

### Test credentials

`test-example.properties` lists the base keys (`pubKey`, `subKey`, `pamPubKey`, `pamSubKey`, `pamSecKey`) and the dedicated DataSync keys (`pamSubKeyDS`, `pamPubKeyDS`, `pamSecKeyDS`). To run integration tests locally, copy it to `test.properties` and fill in real values.

Environment variable fallbacks depend on the suite:

- Integration suites, Kotlin (`pubnub-kotlin-impl`, `com/pubnub/test/Keys.kt`) and Java (`pubnub-gson-impl`, `util/ITTestConfig.java`): OWNER `System.getenv()`, env vars named exactly like the property keys (case-sensitive). The `SDK_*` names are not read.
- KMP common tests: the `pubnub-kotlin-test` buildkonfig `Keys`. When `test.properties` is absent, the base keys come from `SDK_PUB_KEY`, `SDK_SUB_KEY`, `SDK_PAM_PUB_KEY`, `SDK_PAM_SUB_KEY` and `SDK_PAM_SEC_KEY`, and the DataSync keys fall back per key to `SDK_DS_SUB_KEY`, `SDK_DS_PUB_KEY` and `SDK_DS_SECRET_KEY`. Keys still unset default to `demo`.

In CI, `run-tests.yml` sets the `SDK_*` variables for the KMP common tests. `live-integration.yml` runs both integration suites nightly and on demand (not on PRs, not a release gate) and maps the secrets to the property-named variables: `SDK_PUB_KEY` → `pubKey` and so on, and `SDK_DS_SUB_KEY` / `SDK_DS_PUB_KEY` / `SDK_DS_SECRET_KEY` → `pamSubKeyDS` / `pamPubKeyDS` / `pamSecKeyDS` for the DataSync tests.

### Multiplatform targets

KMP targets are gated by `gradle.properties` flags (`ENABLE_TARGET_JS`, `ENABLE_TARGET_IOS_OTHER`, `ENABLE_TARGET_IOS_SIMULATOR_ARM64`, `ENABLE_TARGET_IOS_ALL`). The default profile in this repo enables JVM + JS + iOS simulator (arm64). The iOS targets pull `PubNubSwift` via CocoaPods straight from the `pubnub/swift` Git repository at the tag matching `pubnub_swift` in `gradle/libs.versions.toml` (CocoaPods trunk has been read-only since 2026-12-02, so the trunk spec repo is not used). To build against a local Swift SDK checkout, clone it outside this repo and set `SWIFT_PATH` in `gradle.properties` to that path instead of the published version. There is no Swift checkout inside this repo; do not treat any local Swift clone as an up-to-date reference for Swift SDK behavior unless the user points to it.

## Working rules

- **Behavior fixes ship a regression test.** After changing production behavior, extend or add a test that fails without the fix. Do not stop at the code edit. For bugs, write the failing test first.
- **Source edits go through the `Edit` tool** so each diff can be reviewed. Do not script source changes through Bash (`sed`, `perl`, heredocs, etc.).
- **Do not start implementing until the user explicitly says to.** Approving a plan is not a go-ahead.
- **Git:** commit or push only when asked.
  - **New files:** right after creating one, register it with `git add` (or `git add -N`) so it shows up in the change set. Exception: never `git add` new files under `.claude/` (any depth); leave them untracked unless the user asks. Don't stage edits to existing files until asked to commit, and never `git add -A`/`.`.
  - **Temporary/helper files** go under `build/agent-logs/` (git-ignored) and are never added.
  - **When asked to commit:** `git add` every file going into the commit by explicit path, including new files registered earlier, since they may have changed (`AM`) or been added with `-N`. Don't rely on `git commit -am`: it silently skips untracked files and stages nothing new. Re-check `git status` before committing.
- **Builds, tests and linters go through `scripts/dev/`, never raw `./gradlew`** (in Claude Code a `PreToolUse` hook in `.claude/settings.json` blocks it). The wrappers print one `PASS`/`FAIL` line plus the first failing tests/errors and write the full output to `build/agent-logs/`; read that log only if the summary is not enough.
  - `scripts/dev/check.sh lint | static | compile | unit [module] [--tests X]` — `lint`, `static`, `compile` can be combined in one run (`check.sh static compile`). `static` = ktlint + detekt + Checkstyle + SpotBugs, same as CI. `compile` also compiles the `integrationTest` sources (the existing ITs and the docs samples), as the "Docs snippets" job of `run-tests.yml` does.
  - `scripts/dev/check.sh unit-ios [module] [--tests X]` — iOS simulator tests (`iosSimulatorArm64Test`; macOS + Xcode + CocoaPods only). A local tool; CI runs them inside `check`.
  - `scripts/dev/check.sh unit-js | unit-jvm [module] [--tests X]` — KMP `jsTest` / `jvmTest` (the KMP modules have no `test` task). Always pass `--tests`: `commonTest/.../integration/*` hits the live network. `check.sh yarn-lock` regenerates `kotlin-js-store/yarn.lock` after an npm bump (writes the file).
  - Before reporting Kotlin changes as done, run `scripts/dev/check.sh lint`.
  - Integration tests are **opt-in** (real PubNub, need credentials, see "Test credentials"): `scripts/dev/integration-kotlin.sh`, `integration-gson.sh`, or `integration-both.sh`. Run them only when the user asks; when shared `pubnub-kotlin-impl` internals changed, recommend both suites.
  - `check.sh format` rewrites files; run it only on request.

## Architecture

The repo ships two parallel SDK frontends — Kotlin (multiplatform) and Java (GSON) — backed by a shared JVM implementation.

### Module layout (under `pubnub-kotlin/`)

- `pubnub-kotlin-core-api` — KMP source-only module. Behavior-shaping abstractions: `PNConfiguration`, `RetryConfiguration`, `RetryableEndpointGroup`, `PNLogVerbosity`, `PNHeartbeatNotificationOptions`, logging config. **Default values and enum/sealed-class entries here are part of the public contract.** `commonMain` is platform-agnostic; `jvmMain` adds Retrofit/OkHttp/Gson; `jsMain` wraps the npm `pubnub` package; `appleMain` / `nonJvm` / `nonJs` are intermediate source sets.
- `pubnub-kotlin-api` — KMP public API surface: endpoint contracts (under `com.pubnub.api.endpoints.*`), result models (`com.pubnub.api.models.consumer.*`), `v2` subscriptions/entities/callbacks. Depends on `core-api`.
- `pubnub-kotlin-impl` — **JVM-only** concrete implementation. All `com.pubnub.internal.*` packages live here: `subscribe` (event engine), `presence`, `eventengine`, `endpoints`, `managers`, `interceptor`, `retry`, `logging`, `crypto`, `services` (Retrofit interfaces), `workers`. Has a `generateVersion` task that emits a `Version.kt` from `VERSION_NAME` in `gradle.properties`.
- `pubnub-kotlin-coroutines` — coroutine extensions over the API.
- `pubnub-kotlin-test` — KMP test helpers used by all `commonTest`/`jvmTest` source sets.
- `pubnub-kotlin-docs` — Dokka aggregation.

### Java / GSON SDK (under `pubnub-gson/`)

- `pubnub-gson-api` — Java public API (Java 8+ compatible, no Kotlin types leaked).
- `pubnub-gson-impl` — Java implementation that **delegates to `pubnub-kotlin-impl`**, so a bug fix in the internals usually flows to both SDKs without code change. Uses Lombok and integration tests in `src/integrationTest/java/`.

### Other

- `migration_utils/` — included build (`includeBuild`) holding migration tooling, not published.
- `examples/kotlin-app`, `examples/java-app` — runnable sample apps.

### Build infrastructure

`build-logic/gradle-plugins` is an `includeBuild` providing the `pubnub.*` plugin IDs that all modules apply:

| Plugin | Effect |
|---|---|
| `pubnub.shared` | Maven publishing (skipped for `*-test` modules), ktlint, custom editorconfig, applies the `ktlint-custom-rules` ruleset |
| `pubnub.kotlin-library` | JVM Kotlin library, toolchain 8, `-Xjvm-default=all`, `javaParameters=true` |
| `pubnub.java-library` | Plain Java library |
| `pubnub.multiplatform` | KMP setup with JVM + (optional) JS + (optional) iOS targets, CocoaPods integration for `PubNubSwift`, default hierarchy with `nonJvm` / `nonJs` intermediate source sets |
| `pubnub.test` | Adds `failFast`, JUnit Platform, excludes `**/contract/*.class` from `test`, applies Jacoco |
| `pubnub.integration-test` | Adds `integrationTest` source set + task; `integrationTestImplementation` extends both `implementation` and `testImplementation` |
| `pubnub.ios-simulator-test` | iOS simulator test wiring |
| `pubnub.dokka` | KDoc generation |

Custom ktlint rules live in `build-logic/ktlint-custom-rules` (also an `includeBuild`).

### Public-API discipline

The `*-api` and `*-core-api` modules are consumed by external customers. When changing them:

- Default values on public properties / Builder setters / companion-object constants (timeouts, retry bounds, concurrency caps) are part of the behavior contract — flag changes in PRs.
- Adding/removing/reordering entries in public enums or sealed-class hierarchies is a source-compat break for users with exhaustive `when`.
- KMP `expect` declarations require matching `actual` on every enabled target.
- The public Kotlin SDK is JVM-only; the KMP targets (JS, Apple) are internal, consumed only by the Kotlin Chat SDK. Public KDoc and the public changelog describe JVM behavior only. Document JS/Apple differences in KDoc on the internal `jsMain`/`appleMain` implementations (e.g. `DataSyncImpl.js.kt`, `DataSyncImpl.ios.kt`) and in internal release notes.