## v14.2.2
December 16 2026

#### Modified
- Internal change - added the DataSync API to the Kotlin Multiplatform JS and iOS targets and updated the PubNub JS and Swift SDK dependencies.

## v14.2.1
November 17 2026

#### Fixed
- `reconnect()` now works while the client is connected or connecting. It cancels the subscribe request in progress, skips any pending retry wait and starts a new request at once, without emitting a status. Previously it was ignored, so after a silent network drop no messages arrived until the subscribe timeout (310 s by default). Call `reconnect()` once when connectivity is regained. Fixed the following issues reported by [@JorgeDLS](https://github.com/JorgeDLS): [#437](https://github.com/pubnub/kotlin/issues/437).
- `reconnect()` after a failed first handshake now resumes from the timetoken passed to `subscribe` instead of starting from the latest messages.
- On HTTP/2, `reconnect()` (also after `disconnect()`) now sends the next subscribe request over a new connection. Previously it could be sent over the old, silently dead connection and hang until the subscribe timeout.
- When `heartbeatInterval` is greater than 0, `reconnect()` now sends a presence heartbeat at once instead of waiting for the next interval. A heartbeat in progress, or one waiting to be retried, is cancelled first.
- A presence heartbeat in progress, or its scheduled retry, is now cancelled when leaving channels, so it can no longer mark the user as present again after the leave. A cancelled heartbeat emits no `PNHeartbeatSuccess` or `PNHeartbeatFailed` status.

## v14.2.0
November 04 2026

#### Added
- LegacyCryptoModule and AesCbcCryptoModule can decrypt AES-GCM payloads. Encryption remains unchanged for now.

#### Fixed
- Skip decryption of signals on subscribe.

## v14.1.0
October 19 2026

#### Added
- Add support for categories in grant, grantToken and parseToken methods.

## v14.0.1
October 15 2026

#### Fixed
- Don't retry or deliver result of a canceled subscribe request after disconnect or unsubscribeAll.

## v14.0.0
October 07 2026

#### Added
- Added DataSync feature support.

#### Fixed
- `grantToken` now merges grants that target the same resource id instead of keeping only the last one. For example,                      `ChannelGrant.name("chat", read = true)` together with `ChannelGrant.name("chat", update = true)` produces a single `chat` entry with both `read`  and `update`. Previously the last grant for an id silently replaced the earlier ones. This applies to both `grantToken` overloads, to resources and to patterns.

#### Modified
- (Kotlin) removed the deprecated `grantToken(ttl, meta, authorizedUserId, spacesPermissions, usersPermissions).
- (Java) removed deprecated `authorizedUserId(UserId)`, `spacesPermissions(...)` and `usersPermissions(...)` builder steps from grantToken() .
- (Kotlin and Java) removed the deprecated `SpaceId`, `SpacePermissions` and `UserPermissions` classes .
- (Kotlin) removed extension functions  `toChannelGrant()` and `toUuidGrant()`.
- (Java) removed `GrantTokenEntitiesBuilder` interface.
- Breaking change: (Java) `GrantTokenBuilder.channels(...)` and `channelGroups(...)` now return `GrantTokenBuilder` instead of                             `GrantTokenObjectsBuilder`. `AbstractGrantTokenBuilder` no longer takes a generic type parameter. Chained calls still compile, but code that stores the  result in a `GrantTokenObjectsBuilder` variable must be updated, and code compiled against the previous version must be recompiled.
- Breaking change: (Java) `UUIDGrant` now extends `PNAppContextResource` instead of `PNResource`. It only exposes `get`/`update`/`delete`, so the `isRead()`, `isWrite()`, `isCreate()`, `isManage()` and `isJoin()` getters are gone, and `UUIDGrant` can no longer be used as a `PNResource`.
- Breaking change: new entries were added to public enums and sealed classes `PubNubError` and `RetryableEndpointGroup.DATASYNC` so an exhaustive `when` or `switch` over them no longer compiles: `PubNubError` (codes 185–193: `ENTITY_ID_MISSING`, `ENTITY_CLASS_MISSING`, `JSON_PATCH_OPERATIONS_MISSING`, `DATASYNC_*`), `RetryableEndpointGroup.DATASYNC`, `HttpMethod.PUT`, and `PNOperationType.DataSyncOperation`.

## v13.4.4
September 21 2026

#### Fixed
- Update the distribution description.

## v13.4.3
September 14 2026

#### Added
- Log unrecognised subscribe event types instead of dropping them silently.
- Update dependency.

## v13.4.2
August 12 2026

#### Fixed
- Internal fixes.

## v13.4.1
June 25 2026

#### Fixed
- Improved description of cryptors.
- Modified cipherKeys in snippets to have high-entropy.
- Added description for cryptors that emphasise that cipherKey with high entropy increases security.

## v13.4.0
May 28 2026

#### Added
- Send messages up to 2 MB.
- Reject oversized publishes client-side with a clear error.
- New LogContentConfig with loggedMessageContentMaxBytes + loggedHttpResponseMaxBytes (0 disables, Int.MAX_VALUE unlimited).
- Fingerprint on publish, signal, subscribe and publishFileMessage debug logs.

## v13.3.0
May 14 2026

#### Added
- Isolate heartbeat and leave calls on a dedicated OkHttp client (own dispatcher and connection pool) so transaction-client bursts(publish, signals, history, objects, files, message actions) can't starve heartbeats on HTTP/1.1 or cause TCP head-of-line blocking on HTTP/2.
- Added HTTP version in Response log message.  .

## v13.2.1
May 11 2026

## v13.1.1
March 23 2026

#### Fixed
- Internal fixes.

## v13.1.0
February 26 2026

#### Added
-  Update kotlin to 2.2.21 and okHttp to 5.3.2.

## v13.0.0
February 11 2026

#### Added
- Upgrade kotlinx-datetime to 0.7.1.
- `com.pubnub.api.utils.Instant` is now an SDK value type and is not implicitly interchangeable with `kotlin.time.Instant` and `kotlinx.datetime.Instant` anymore.

#### Migration
- If you previously used `kotlinx.datetime` extensions directly on PubNub `Instant`, use `Instant.toLocalDateTime(TimeZone)`.
- If you previously did `val instant = localDateTime.toInstant(zone)` or `TimetokenUtil.instantToTimetoken(instant)`, use instead `TimetokenUtil.localDateTimeToInstant(localDateTime, zone)` or `TimetokenUtil.localDateTimeToTimetoken(localDateTime, zone)`.

## v12.1.4
January 22 2026

#### Fixed
- Internal fixes.

## v12.1.3
January 20 2026

#### Fixed
- Internal fixes.

## v12.1.2
January 15 2026

#### Fixed
- Internal changes - updated Dokka lib version.

## v12.1.1
January 13 2026

#### Fixed
- Internal fixes.

## v12.1.0
January 12 2026

#### Added
- Added config properties: connectionPoolMaxIdleConnections and connectionPoolKeepAliveDuration. connectionPoolMaxIdleConnections allows to disable connection pool when set to 0.

## v12.0.4
December 18 2025

#### Fixed
- Internal changes.

## v12.0.3
December 16 2025

#### Fixed
- Internal changes - added logLevel for KMP tests.

## v12.0.2
December 09 2025

#### Fixed
- Prevent resubscribe to previously subscribed entities.

## v12.0.1
November 19 2025

#### Fixed
- Fixed upload/download encrypted file API. When file is encrypted application/octet-stream data format is enforced regardless of original file type (image/jpeg, video/mp4, text/plain) or server's suggested Content-Type from generateUploadUrl.
- Removed redundant buffering when parsing encrypted data.

## v12.0.0
November 10 2025

#### Added
- Added UploadFileEndpoint that is AWS S3 upload to general retryConfiguration.
- Breaking change: Moved publishFileMessage API to use the general retryConfiguration instead of the old fileMessagePublishRetryLimit -based retry mechanism.
- Breaking change: deprecated config property fileMessagePublishRetryLimit that is no longer used by publishFileMessage API. From now on all operations that make up sendFile API which are generate upload like, upload file and publish file message are controlled by retryConfiguration.

## v11.0.0
October 21 2025

#### Added
- Added limit and offset parameters for hereNow. Number of returned users per channel by default is limited to 1000. Breaking change.

#### Fixed
- Single-channel hereNow with includeUUIDs=false now returns channel data in the channels map for consistency with multi-channel behaviour. Previously, the channels map was empty in this scenario, forcing reliance on totalOccupancy field only. Breaking change.
- Removed possibility to use deprecated MPNS -Microsoft Push Notification Service. Breaking change.
- Added deprecation warning for GCP and old APNS PushType. .
- In case FCM is chosen as PushType type REST query param gets fcm value instead of gcm.

## v10.6.0
September 11 2025

#### Added
- Added structured log statements throughout the system in transport layer, crypto module, serialization, API calls, etc.
- Added deprecation warning for logVerbosity and httpLoggingInterceptor config params. For logging configuration we advise using SLF4J implementation lib like logback or log4j2 and their config capabilities.
- Added new config property called customLoggers, which can bu used when customer needs can not be implemented using configuration options of SLF4J implementation libs like logback or log4j2.

## v10.5.8
August 06 2025

#### Fixed
- Internal fixes.

## v10.5.7
July 31 2025

#### Fixed
- Internal fixes.

## v10.5.6
July 31 2025

#### Fixed
- Internal change - enabled EE for JS target in KMP tests.

## v10.5.5
July 30 2025

#### Fixed
- Internal fixes.

## v10.5.4
July 21 2025

#### Fixed
- Internal change - expose reconnect and disconnect in KMP .

## v10.5.3
July 15 2025

#### Fixed
- Internal fixes.

## v10.5.2
May 15 2025

#### Fixed
- Internal fixes.

## v10.5.1
May 13 2025

#### Fixed
- Internal fixes.

## v10.5.0
April 29 2025

#### Added
- Updated kotlin version to 2.1.20.

#### Fixed
- Make network calls be logged using slf4j.

## v10.4.7
April 15 2025

#### Fixed
- Heartbeat is sent for subscribe when presenceTimeout or heartbeatInterval not set.

## v10.4.6
March 20 2025

#### Fixed
- Internal fixes.

## v10.4.5
March 07 2025

#### Fixed
- Internal fixes.

## v10.4.4
March 07 2025

#### Fixed
- Internal fixes.

## v10.4.3
February 28 2025

#### Fixed
- Internal fixes.

## v10.4.2
February 25 2025

#### Fixed
- Added deprecation warning to grant methods.

## v10.4.1
January 24 2025

#### Fixed
- PubNub.forceDestroy should cause okHttpClient executor service to shutDown immediately.

## v10.4.0
January 21 2025

#### Added
- A new optional parameter `ifMatchesEtag` is added to `setUUIDMetadata` and `setChannelMetadata`. When provided, the server compares the argument value with the ETag on the server and if they don't match a HTTP 412 error is returned.

## v10.3.4
January 13 2025

#### Fixed
- Internal fixes.

## v10.3.3
January 07 2025

#### Fixed
- Added validation for Leave and Heartbeat to ensure user receives an error when providing empty strings for channels or groups.

#### Modified
- Internal refactor.

## v10.3.2
December 16 2024

#### Modified
- Internal fixes.

## v10.3.1
December 12 2024

#### Modified
- Internal changes for Chat SDK.

## v10.3.0
December 05 2024

#### Added
- Added type aka. membershipType to Memberships and ChannelMembers APIs. Added also a way to specify optional data being added to the response for Membership and ChannelMembers APIs.

## v10.2.1
December 03 2024

#### Modified
- Internal changes in preparation for other releases.

## v10.2.0
November 18 2024

#### Added
- Added customMessageType to publish, signal, file, subscribe and history.

## v10.1.0
November 06 2024

#### Added
- Add extension selection and support for single file in migration_tool.
- Move shared java/kotlin APIs to a shared module.
- Added timetoken utils methods.
- Added getToken to Kotlin SDK.
- Added authToken (PAM v3) to Kotlin SDK PNConfiguration.

#### Fixed
- Fix for NullPointerException in `pubnub-gson` when grant() is called without authKeys.

## v10.0.0
September 24 2024

#### Added
- `PatchValue` is now used in objects returning optional data from the server, such as `PNChannelMetadata`, `PNUUIDMetadata` for example.
- Removed mutable `PNConfiguration` classes which were deprecated in previous releases.

#### Fixed
- A migration script is provided with this release to help with package name changes.

#### Modified
- Please consult the migration guide for JVM SDKs version 10.0.0 for required changes to your code.

## v9.2.4
August 19 2024

#### Fixed
- Fixes a crash on Android after `PubNub.destroy` is called and there are requests running.

## v9.2.3
July 29 2024

#### Fixed
- Fixed incorrect multiple callbacks (with exception) when sending files.

## v9.2.2
July 04 2024

#### Fixed
- SetState via Heartbeat fix.

## v9.2.1
July 02 2024

#### Added
- Add missing `auth_method` to APNS2 configuration.

## v9.2.0
June 11 2024

#### Added
- Add new FCMPayloadV2 for required new FCM push message format.

#### Fixed
- Disallow DTD in XML parser and enable SecureRandom.

## v9.1.1
April 15 2024

#### Fixed
- The parameter names were not saved in compiled class files and were shown as `o`, `s1` etc. in the IDE. This change fixes the SDK to correctly show parameter names.

## v9.1.0
April 09 2024

#### Added
- Added methods for publishing messages and signals on the `Channel` class. Also added new builder factories on `PubNub` with required parameters provided upfront, e.g. `PubNub.publish(message,channel)`. .
- Allow overriding certain PubNub configuration options per API call through `Endpoint.overrideConfiguration`.

#### Modified
- Remaining classes from `com.pubnub.internal` package were hidden from compilation classpath. Users should only use classes in `com.pubnub.api` package.

## v9.0.0
March 28 2024

#### Modified
- From now on, Java and Kotlin SDKs will be versioned and released together, and clients using both SDKs will get new features and bug fixes at the same time.
- RemoteAction.async() now provides a single `Result<Output>` parameter to the callback. Please see documentation for details.
- PubNub initialization must be done through `PubNub.create()`. Constructor initialization is disallowed.
- There is a new immutable PNConfiguration class with builder. The old PNConfiguration class is marked deprecated, but functional for the time being.
- Internal classes and interfaces have been moved to the `com.pubnub.internal` classes or removed from the compile classpath. You should not use them in your app. All user facing classes are in `com.pubnub.api` package.

## v8.0.0
February 22 2024

#### Added
- A new version of subscription and presence handling is enabled by default (`enableEventEngine` flag is set to `true`). Please consult the documentation for new PNStatus values that are emitted for subscriptions, as code changes might be required to support this change.
- Added support for scoped event listeners using new entity objects: Channels, ChannelGroups, ChannelMetadata and UserMetadata.

## v7.8.1
February 06 2024

#### Fixed
- Fixed transitions so that SubscribeEvenEngine can handle multiple subscribe calls executed one by one.
- Add missing Leave events with EE enabled and heartbeat = 0.



## v7.8.0
January 17 2024

#### Added
- Added `enableEventEngine`, `retryConfiguration` and `maintainPresenceState` configuration flags.

## v7.7.4
November 28 2023

#### Added
- Add `error` field to `PNFileEventResult` and set it in case of decryption failure.

## v7.7.3
November 23 2023

#### Fixed
- Handle unencrypted message in subscribe and history when crypto configured (error flag is set on message result).

## v7.7.2
November 08 2023

#### Fixed
- Fixed reading unencrypted history message when crypto is configured.



## v7.7.1
October 30 2023

#### Fixed
- Updated the JSON lib to version 20231013.
- Changed license type from MIT to PubNub Software Development Kit License.

## v7.7.0
October 16 2023

#### Added
- Add crypto module that allows configure SDK to encrypt and decrypt messages.

#### Fixed
- Improved security of crypto implementation by adding enhanced AES-CBC cryptor.

## v7.6.0
August 14 2023

#### Added
- Kotlin SDK doesn't depend on Jackson library anymore. This reduces the size of required dependencies which should result in size reduction of applications that use Kotlin SDK.

## v7.5.0
April 19 2023

#### Added
- It's now possible to return messageType in PNFetchMessageItem from fetchMessages method. Possible values are either Message or File .

## v7.4.3
April 11 2023

#### Fixed
- Do not cancel subscribe call on set state.

## v7.4.2
March 07 2023

#### Fixed
- Remove deprecation for Grant Token methods.
- Update Jackson and Json libraries to avoid vulnerabilities.

## v7.4.1
February 02 2023

#### Fixed
- Uploading an encrypted file correctly sets the content size in the multipart body.

## v7.4.0
September 20 2022

#### Added
- PNFileEventResult has messageJson field with the same JsonElement type as in other events.

## v7.3.2
July 21 2022

#### Fixed
- Gson, logback.
- Removed "create" for space as a valid permission that can be assigned to token.

## v7.3.1
June 28 2022

#### Fixed
- Renamed name to id in SpacePermissions.

## v7.3.0
June 28 2022

#### Added
- Introduced new GrantToken method with no channel groups.

## v7.2.0
June 14 2022

#### Added
- PNChannelMetadata and PNUUIDMetadata has status and type now.
- PNChannelMembership and PNMember has status now.

#### Fixed
- It's possible to sort memberships and members by nested fields.

## v7.1.0
May 23 2022

#### Added
- Upgrade okhttp library .

## v7.0.1
April 19 2022

#### Fixed
- Update Jackson library with fixes for CVE-2020-36518.

## v7.0.0
January 12 2022

#### Modified
- BREAKING CHANGES: uuid is required parameter in PNConfiguration constructor.

## v6.3.0
December 16 2021

#### Added
- Add revoke token feature.

## [v6.2.0](https://github.com/pubnub/kotlin/releases/tag/v6.2.0)
October 6 2021

[Full Changelog](https://github.com/pubnub/kotlin/compare/v6.1.0...v6.2.0)

- Acceptance tests plugged into CI pipeline. 
- Internal telemetry enhancement. 
- Meta field exposed correctly in PNToken class. 


