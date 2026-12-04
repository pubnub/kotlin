package com.pubnub.api.datasync

import cocoapods.PubNubSwift.KMPDataSyncChannel
import cocoapods.PubNubSwift.KMPDataSyncEntity
import cocoapods.PubNubSwift.KMPDataSyncMembership
import cocoapods.PubNubSwift.KMPDataSyncPage
import cocoapods.PubNubSwift.KMPDataSyncRelationship
import cocoapods.PubNubSwift.KMPDataSyncSortField
import cocoapods.PubNubSwift.KMPDataSyncUser
import cocoapods.PubNubSwift.KMPPubNub
import cocoapods.PubNubSwift.createDataSyncChannelWithClassName
import cocoapods.PubNubSwift.createDataSyncEntityWithClassName
import cocoapods.PubNubSwift.createDataSyncMembershipWithChannelId
import cocoapods.PubNubSwift.createDataSyncRelationshipWithClassName
import cocoapods.PubNubSwift.createDataSyncUserWithClassName
import cocoapods.PubNubSwift.getDataSyncChannelWithId
import cocoapods.PubNubSwift.getDataSyncChannelsWithClassName
import cocoapods.PubNubSwift.getDataSyncEntitiesWithClassName
import cocoapods.PubNubSwift.getDataSyncEntityWithId
import cocoapods.PubNubSwift.getDataSyncMembershipWithId
import cocoapods.PubNubSwift.getDataSyncMembershipsWithChannelId
import cocoapods.PubNubSwift.getDataSyncRelationshipWithId
import cocoapods.PubNubSwift.getDataSyncRelationshipsWithClassName
import cocoapods.PubNubSwift.getDataSyncUserWithId
import cocoapods.PubNubSwift.getDataSyncUsersWithClassName
import cocoapods.PubNubSwift.removeDataSyncChannelWithId
import cocoapods.PubNubSwift.removeDataSyncEntityWithId
import cocoapods.PubNubSwift.removeDataSyncMembershipWithId
import cocoapods.PubNubSwift.removeDataSyncRelationshipWithId
import cocoapods.PubNubSwift.removeDataSyncUserWithId
import cocoapods.PubNubSwift.setDataSyncChannelWithId
import cocoapods.PubNubSwift.setDataSyncEntityWithId
import cocoapods.PubNubSwift.setDataSyncMembershipWithId
import cocoapods.PubNubSwift.setDataSyncRelationshipWithId
import cocoapods.PubNubSwift.setDataSyncUserWithId
import cocoapods.PubNubSwift.updateDataSyncChannelWithId
import cocoapods.PubNubSwift.updateDataSyncEntityWithId
import cocoapods.PubNubSwift.updateDataSyncMembershipWithId
import cocoapods.PubNubSwift.updateDataSyncRelationshipWithId
import cocoapods.PubNubSwift.updateDataSyncUserWithId
import com.pubnub.api.endpoints.datasync.channel.CreateChannel
import com.pubnub.api.endpoints.datasync.channel.GetChannel
import com.pubnub.api.endpoints.datasync.channel.GetChannels
import com.pubnub.api.endpoints.datasync.channel.RemoveChannel
import com.pubnub.api.endpoints.datasync.channel.SetChannel
import com.pubnub.api.endpoints.datasync.channel.UpdateChannel
import com.pubnub.api.endpoints.datasync.entity.CreateEntity
import com.pubnub.api.endpoints.datasync.entity.GetEntities
import com.pubnub.api.endpoints.datasync.entity.GetEntity
import com.pubnub.api.endpoints.datasync.entity.RemoveEntity
import com.pubnub.api.endpoints.datasync.entity.SetEntity
import com.pubnub.api.endpoints.datasync.entity.UpdateEntity
import com.pubnub.api.endpoints.datasync.membership.CreateMembership
import com.pubnub.api.endpoints.datasync.membership.GetMembership
import com.pubnub.api.endpoints.datasync.membership.GetMemberships
import com.pubnub.api.endpoints.datasync.membership.RemoveMembership
import com.pubnub.api.endpoints.datasync.membership.SetMembership
import com.pubnub.api.endpoints.datasync.membership.UpdateMembership
import com.pubnub.api.endpoints.datasync.relationship.CreateRelationship
import com.pubnub.api.endpoints.datasync.relationship.GetRelationship
import com.pubnub.api.endpoints.datasync.relationship.GetRelationships
import com.pubnub.api.endpoints.datasync.relationship.RemoveRelationship
import com.pubnub.api.endpoints.datasync.relationship.SetRelationship
import com.pubnub.api.endpoints.datasync.relationship.UpdateRelationship
import com.pubnub.api.endpoints.datasync.user.CreateUser
import com.pubnub.api.endpoints.datasync.user.GetUser
import com.pubnub.api.endpoints.datasync.user.GetUsers
import com.pubnub.api.endpoints.datasync.user.RemoveUser
import com.pubnub.api.endpoints.datasync.user.SetUser
import com.pubnub.api.endpoints.datasync.user.UpdateUser
import com.pubnub.api.models.consumer.datasync.PNDataSyncClassLevel
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncCreateChannelResult
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncGetChannelResult
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncGetChannelsResult
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncRemoveChannelResult
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncSetChannelResult
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncUpdateChannelResult
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncCreateEntityResult
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncGetEntitiesResult
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncGetEntityResult
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncRemoveEntityResult
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncSetEntityResult
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncUpdateEntityResult
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncCreateMembershipResult
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncGetMembershipResult
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncGetMembershipsResult
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncRemoveMembershipResult
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncSetMembershipResult
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncUpdateMembershipResult
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncCreateRelationshipResult
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncGetRelationshipResult
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncGetRelationshipsResult
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncRemoveRelationshipResult
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncSetRelationshipResult
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncUpdateRelationshipResult
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncCreateUserResult
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncGetUserResult
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncGetUsersResult
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncRemoveUserResult
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncSetUserResult
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncUpdateUserResult
import com.pubnub.api.v2.callbacks.Consumer
import com.pubnub.api.v2.callbacks.Result
import com.pubnub.kmp.AppleDataSyncCapabilities
import com.pubnub.kmp.AppleDataSyncStatus
import com.pubnub.kmp.PNFuture
import com.pubnub.kmp.appleDataSyncPatchOps
import com.pubnub.kmp.appleDataSyncWriteValue
import com.pubnub.kmp.asFuture
import com.pubnub.kmp.onFailureHandler
import com.pubnub.kmp.onSuccessHandler
import com.pubnub.kmp.onSuccessHandler2
import com.pubnub.kmp.onSuccessReturnValue
import com.pubnub.kmp.toFields
import com.pubnub.kmp.toPNDataSyncChannel
import com.pubnub.kmp.toPNDataSyncEntity
import com.pubnub.kmp.toPNDataSyncMembership
import com.pubnub.kmp.toPNDataSyncPage
import com.pubnub.kmp.toPNDataSyncRelationship
import com.pubnub.kmp.toPNDataSyncUser
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSNumber

private typealias AppleCall<R> = (Consumer<Result<R>>) -> Unit

/**
 * Builds a DataSync future: [check] (JVM-parity local check) and [prepare] (value conversion and probes, which may
 * throw [IllegalArgumentException] / [UnsupportedOperationException]) run before any Swift call. A failure there
 * becomes a failed future with `statusCode = 0` and the typed cause.
 */
private fun <R> dataSyncFuture(check: DataSyncLocalFailure?, prepare: () -> AppleCall<R>): PNFuture<R> {
    if (check != null) {
        return check.toException().asFuture()
    }
    val call = try {
        prepare()
    } catch (e: IllegalArgumentException) {
        return DataSyncPlatformSupport.preIoFailure(e).asFuture()
    } catch (e: UnsupportedOperationException) {
        return DataSyncPlatformSupport.preIoFailure(e).asFuture()
    }
    return PNFuture { callback -> call(callback) }
}

/** A null or blank `ifMatch` means no precondition (`DataSync.kt`). */
private fun String?.ifMatchOrNull(): String? = this?.takeIf { it.isNotBlank() }

@OptIn(ExperimentalForeignApi::class)
private fun List<PNDataSyncSortField>.toApple(): List<KMPDataSyncSortField> =
    map { KMPDataSyncSortField(property = it.property, ascending = it.ascending) }

private fun Int?.toNSNumber(): NSNumber? = this?.let { NSNumber(int = it) }

private fun requireSetSelectors(op: String) {
    if (!AppleDataSyncCapabilities.setOperations) {
        throw AppleDataSyncCapabilities.missingSetOperations(op)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun List<*>?.entities() =
    orEmpty().filterIsInstance<KMPDataSyncEntity>().map { it.toFields().toPNDataSyncEntity() }

@OptIn(ExperimentalForeignApi::class)
private fun List<*>?.users() =
    orEmpty().filterIsInstance<KMPDataSyncUser>().map { it.toFields().toPNDataSyncUser() }

@OptIn(ExperimentalForeignApi::class)
private fun List<*>?.channels() =
    orEmpty().filterIsInstance<KMPDataSyncChannel>().map { it.toFields().toPNDataSyncChannel() }

@OptIn(ExperimentalForeignApi::class)
private fun List<*>?.memberships() =
    orEmpty().filterIsInstance<KMPDataSyncMembership>().map { it.toFields().toPNDataSyncMembership() }

@OptIn(ExperimentalForeignApi::class)
private fun List<*>?.relationships() =
    orEmpty().filterIsInstance<KMPDataSyncRelationship>().map { it.toFields().toPNDataSyncRelationship() }

private const val OK = AppleDataSyncStatus.OK
private const val CREATED = AppleDataSyncStatus.CREATED

/**
 * Apple DataSync over PubNubSwift's `KMPPubNub` DataSync API (PubNubSwift 11.2.0+). The HTTP status is not exposed by
 * Swift, so it is synthesized (D3): `create*` 201, `set*` 201 when `createdAt == updatedAt` else 200, others 200.
 *
 * KMP-only behavior. The public KDoc describes JVM only, because KMP is used internally (Kotlin Chat SDK). Where Apple
 * differs from JVM:
 * - Writes (`payload`, patch `value`): only JSON-representable values ([DataSyncJsonValues]). Below PubNubSwift 11.2.1
 *   a non-boolean number equal to 0 or 1 fails before I/O, because Swift would send it as a JSON boolean
 *   (`AppleJsonNumberFidelity`). A `null` patch value is sent as JSON `null` (JVM omits the key).
 * - Reads: integers are `Long`, other numbers `Double`, and an unsigned value above `Long.MAX_VALUE` is a positive
 *   `Double` (`fromAppleJson`). Read numbers with `(v as Number)`. Timestamps are re-rendered by Swift as ISO-8601 UTC
 *   with milliseconds.
 * - An unknown patch `op` fails before I/O with `statusCode = 0` (JVM gets HTTP 400 from the server).
 * - Realtime events: Swift does not expose the envelope, so `source` is always `"data-sync"` and `version` is `""`.
 *   `classLevel` is `null` on membership and relationship set events. A malformed event is dropped and logged with
 *   `NSLog` once per `(type, event)` (`dataSyncDropLog`); JVM logs every drop at debug level.
 */
@OptIn(ExperimentalForeignApi::class)
internal class DataSyncImpl(private val pubnub: KMPPubNub) : DataSync {
    // ---------------------------------------------------------------- entity

    override fun getEntity(entityId: String): GetEntity {
        val future = dataSyncFuture<PNDataSyncGetEntityResult>(DataSyncPlatformSupport.localCheckId(entityId)) {
            { cb ->
                pubnub.getDataSyncEntityWithId(
                    id = entityId,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncEntity? ->
                        PNDataSyncGetEntityResult(OK, requireNotNull(it).toFields().toPNDataSyncEntity())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetEntity, PNFuture<PNDataSyncGetEntityResult> by future {}
    }

    override fun createEntity(
        className: String,
        classVersion: Int,
        classLevel: PNDataSyncClassLevel?,
        entityId: String?,
        status: String?,
        payload: Any?,
    ): CreateEntity {
        val future = dataSyncFuture<PNDataSyncCreateEntityResult>(null) {
            val value = appleDataSyncWriteValue("createEntity", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.createDataSyncEntityWithClassName(
                    className = className,
                    classVersion = classVersion.toLong(),
                    classLevel = classLevel?.value,
                    id = entityId,
                    status = status,
                    payload = value,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncEntity? ->
                        PNDataSyncCreateEntityResult(CREATED, requireNotNull(it).toFields().toPNDataSyncEntity())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : CreateEntity, PNFuture<PNDataSyncCreateEntityResult> by future {}
    }

    override fun removeEntity(entityId: String, ifMatch: String?): RemoveEntity {
        val future = dataSyncFuture<PNDataSyncRemoveEntityResult>(DataSyncPlatformSupport.localCheckId(entityId)) {
            { cb ->
                pubnub.removeDataSyncEntityWithId(
                    id = entityId,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessReturnValue(PNDataSyncRemoveEntityResult(OK)),
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : RemoveEntity, PNFuture<PNDataSyncRemoveEntityResult> by future {}
    }

    override fun getEntities(
        className: String,
        classVersion: Int?,
        classLevel: PNDataSyncClassLevel?,
        filterFast: String?,
        filter: String?,
        sort: List<PNDataSyncSortField>,
        limit: Int?,
        cursor: String?,
    ): GetEntities {
        val future = dataSyncFuture<PNDataSyncGetEntitiesResult>(DataSyncPlatformSupport.localCheckSort(sort)) {
            { cb ->
                pubnub.getDataSyncEntitiesWithClassName(
                    className = className,
                    classVersion = classVersion.toNSNumber(),
                    classLevel = classLevel?.value,
                    cursor = cursor,
                    limit = limit.toNSNumber(),
                    filterFast = filterFast,
                    filter = filter,
                    sort = sort.toApple(),
                    onSuccess = cb.onSuccessHandler2 { list: List<*>?, page: KMPDataSyncPage? ->
                        PNDataSyncGetEntitiesResult(OK, list.entities(), page.toPNDataSyncPage())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetEntities, PNFuture<PNDataSyncGetEntitiesResult> by future {}
    }

    override fun updateEntity(entityId: String, operations: List<PNJsonPatchOperation>, ifMatch: String?): UpdateEntity {
        val check = DataSyncPlatformSupport.localCheckUpdate(entityId, operations)
        val future = dataSyncFuture<PNDataSyncUpdateEntityResult>(check) {
            val ops = appleDataSyncPatchOps("updateEntity", operations)
            return@dataSyncFuture { cb ->
                pubnub.updateDataSyncEntityWithId(
                    id = entityId,
                    operations = ops,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncEntity? ->
                        PNDataSyncUpdateEntityResult(OK, requireNotNull(it).toFields().toPNDataSyncEntity())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : UpdateEntity, PNFuture<PNDataSyncUpdateEntityResult> by future {}
    }

    override fun setEntity(
        entityId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
    ): SetEntity {
        val future = dataSyncFuture<PNDataSyncSetEntityResult>(DataSyncPlatformSupport.localCheckId(entityId)) {
            requireSetSelectors("setEntity")
            val value = appleDataSyncWriteValue("setEntity", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.setDataSyncEntityWithId(
                    entityId = entityId,
                    classVersion = classVersion.toLong(),
                    className = className,
                    classLevel = classLevel?.value,
                    status = status,
                    payload = value,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncEntity? ->
                        val fields = requireNotNull(it).toFields()
                        PNDataSyncSetEntityResult(AppleDataSyncStatus.forSet(fields), fields.toPNDataSyncEntity())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : SetEntity, PNFuture<PNDataSyncSetEntityResult> by future {}
    }

    // ---------------------------------------------------------------- user

    override fun getUser(userId: String): GetUser {
        val future = dataSyncFuture<PNDataSyncGetUserResult>(DataSyncPlatformSupport.localCheckId(userId)) {
            { cb ->
                pubnub.getDataSyncUserWithId(
                    id = userId,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncUser? ->
                        PNDataSyncGetUserResult(OK, requireNotNull(it).toFields().toPNDataSyncUser())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetUser, PNFuture<PNDataSyncGetUserResult> by future {}
    }

    override fun createUser(
        classVersion: Int,
        userId: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
        status: String?,
        payload: Any?,
    ): CreateUser {
        val future = dataSyncFuture<PNDataSyncCreateUserResult>(null) {
            val value = appleDataSyncWriteValue("createUser", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.createDataSyncUserWithClassName(
                    className = className,
                    classVersion = classVersion.toLong(),
                    classLevel = classLevel?.value,
                    id = userId,
                    status = status,
                    payload = value,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncUser? ->
                        PNDataSyncCreateUserResult(CREATED, requireNotNull(it).toFields().toPNDataSyncUser())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : CreateUser, PNFuture<PNDataSyncCreateUserResult> by future {}
    }

    override fun removeUser(userId: String, ifMatch: String?): RemoveUser {
        val future = dataSyncFuture<PNDataSyncRemoveUserResult>(DataSyncPlatformSupport.localCheckId(userId)) {
            { cb ->
                pubnub.removeDataSyncUserWithId(
                    id = userId,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessReturnValue(PNDataSyncRemoveUserResult(OK)),
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : RemoveUser, PNFuture<PNDataSyncRemoveUserResult> by future {}
    }

    override fun getUsers(
        className: String?,
        classVersion: Int?,
        classLevel: PNDataSyncClassLevel?,
        filterFast: String?,
        filter: String?,
        sort: List<PNDataSyncSortField>,
        limit: Int?,
        cursor: String?,
    ): GetUsers {
        val future = dataSyncFuture<PNDataSyncGetUsersResult>(DataSyncPlatformSupport.localCheckSort(sort)) {
            { cb ->
                pubnub.getDataSyncUsersWithClassName(
                    className = className,
                    classVersion = classVersion.toNSNumber(),
                    classLevel = classLevel?.value,
                    cursor = cursor,
                    limit = limit.toNSNumber(),
                    filterFast = filterFast,
                    filter = filter,
                    sort = sort.toApple(),
                    onSuccess = cb.onSuccessHandler2 { list: List<*>?, page: KMPDataSyncPage? ->
                        PNDataSyncGetUsersResult(OK, list.users(), page.toPNDataSyncPage())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetUsers, PNFuture<PNDataSyncGetUsersResult> by future {}
    }

    override fun updateUser(userId: String, operations: List<PNJsonPatchOperation>, ifMatch: String?): UpdateUser {
        val check = DataSyncPlatformSupport.localCheckUpdate(userId, operations)
        val future = dataSyncFuture<PNDataSyncUpdateUserResult>(check) {
            val ops = appleDataSyncPatchOps("updateUser", operations)
            return@dataSyncFuture { cb ->
                pubnub.updateDataSyncUserWithId(
                    id = userId,
                    operations = ops,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncUser? ->
                        PNDataSyncUpdateUserResult(OK, requireNotNull(it).toFields().toPNDataSyncUser())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : UpdateUser, PNFuture<PNDataSyncUpdateUserResult> by future {}
    }

    override fun setUser(
        userId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
    ): SetUser {
        val future = dataSyncFuture<PNDataSyncSetUserResult>(DataSyncPlatformSupport.localCheckId(userId)) {
            requireSetSelectors("setUser")
            val value = appleDataSyncWriteValue("setUser", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.setDataSyncUserWithId(
                    userId = userId,
                    classVersion = classVersion.toLong(),
                    className = className,
                    classLevel = classLevel?.value,
                    status = status,
                    payload = value,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncUser? ->
                        val fields = requireNotNull(it).toFields()
                        PNDataSyncSetUserResult(AppleDataSyncStatus.forSet(fields), fields.toPNDataSyncUser())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : SetUser, PNFuture<PNDataSyncSetUserResult> by future {}
    }

    // ---------------------------------------------------------------- channel

    override fun getChannel(channelId: String): GetChannel {
        val future = dataSyncFuture<PNDataSyncGetChannelResult>(DataSyncPlatformSupport.localCheckId(channelId)) {
            { cb ->
                pubnub.getDataSyncChannelWithId(
                    id = channelId,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncChannel? ->
                        PNDataSyncGetChannelResult(OK, requireNotNull(it).toFields().toPNDataSyncChannel())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetChannel, PNFuture<PNDataSyncGetChannelResult> by future {}
    }

    override fun createChannel(
        classVersion: Int,
        channelId: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
        status: String?,
        payload: Any?,
    ): CreateChannel {
        val future = dataSyncFuture<PNDataSyncCreateChannelResult>(null) {
            val value = appleDataSyncWriteValue("createChannel", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.createDataSyncChannelWithClassName(
                    className = className,
                    classVersion = classVersion.toLong(),
                    classLevel = classLevel?.value,
                    id = channelId,
                    status = status,
                    payload = value,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncChannel? ->
                        PNDataSyncCreateChannelResult(CREATED, requireNotNull(it).toFields().toPNDataSyncChannel())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : CreateChannel, PNFuture<PNDataSyncCreateChannelResult> by future {}
    }

    override fun removeChannel(channelId: String, ifMatch: String?): RemoveChannel {
        val future = dataSyncFuture<PNDataSyncRemoveChannelResult>(DataSyncPlatformSupport.localCheckId(channelId)) {
            { cb ->
                pubnub.removeDataSyncChannelWithId(
                    id = channelId,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessReturnValue(PNDataSyncRemoveChannelResult(OK)),
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : RemoveChannel, PNFuture<PNDataSyncRemoveChannelResult> by future {}
    }

    override fun getChannels(
        className: String?,
        classVersion: Int?,
        classLevel: PNDataSyncClassLevel?,
        filterFast: String?,
        filter: String?,
        sort: List<PNDataSyncSortField>,
        limit: Int?,
        cursor: String?,
    ): GetChannels {
        val future = dataSyncFuture<PNDataSyncGetChannelsResult>(DataSyncPlatformSupport.localCheckSort(sort)) {
            { cb ->
                pubnub.getDataSyncChannelsWithClassName(
                    className = className,
                    classVersion = classVersion.toNSNumber(),
                    classLevel = classLevel?.value,
                    cursor = cursor,
                    limit = limit.toNSNumber(),
                    filterFast = filterFast,
                    filter = filter,
                    sort = sort.toApple(),
                    onSuccess = cb.onSuccessHandler2 { list: List<*>?, page: KMPDataSyncPage? ->
                        PNDataSyncGetChannelsResult(OK, list.channels(), page.toPNDataSyncPage())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetChannels, PNFuture<PNDataSyncGetChannelsResult> by future {}
    }

    override fun updateChannel(
        channelId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateChannel {
        val check = DataSyncPlatformSupport.localCheckUpdate(channelId, operations)
        val future = dataSyncFuture<PNDataSyncUpdateChannelResult>(check) {
            val ops = appleDataSyncPatchOps("updateChannel", operations)
            return@dataSyncFuture { cb ->
                pubnub.updateDataSyncChannelWithId(
                    id = channelId,
                    operations = ops,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncChannel? ->
                        PNDataSyncUpdateChannelResult(OK, requireNotNull(it).toFields().toPNDataSyncChannel())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : UpdateChannel, PNFuture<PNDataSyncUpdateChannelResult> by future {}
    }

    override fun setChannel(
        channelId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
    ): SetChannel {
        val future = dataSyncFuture<PNDataSyncSetChannelResult>(DataSyncPlatformSupport.localCheckId(channelId)) {
            requireSetSelectors("setChannel")
            val value = appleDataSyncWriteValue("setChannel", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.setDataSyncChannelWithId(
                    channelId = channelId,
                    classVersion = classVersion.toLong(),
                    className = className,
                    classLevel = classLevel?.value,
                    status = status,
                    payload = value,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncChannel? ->
                        val fields = requireNotNull(it).toFields()
                        PNDataSyncSetChannelResult(AppleDataSyncStatus.forSet(fields), fields.toPNDataSyncChannel())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : SetChannel, PNFuture<PNDataSyncSetChannelResult> by future {}
    }

    // ---------------------------------------------------------------- membership

    override fun getMembership(membershipId: String): GetMembership {
        val check = DataSyncPlatformSupport.localCheckId(membershipId)
        val future = dataSyncFuture<PNDataSyncGetMembershipResult>(check) {
            { cb ->
                pubnub.getDataSyncMembershipWithId(
                    id = membershipId,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncMembership? ->
                        PNDataSyncGetMembershipResult(OK, requireNotNull(it).toFields().toPNDataSyncMembership())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetMembership, PNFuture<PNDataSyncGetMembershipResult> by future {}
    }

    override fun createMembership(
        channelId: String,
        userId: String,
        classVersion: Int,
        membershipId: String?,
        status: String?,
        payload: Any?,
    ): CreateMembership {
        val future = dataSyncFuture<PNDataSyncCreateMembershipResult>(null) {
            val value = appleDataSyncWriteValue("createMembership", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.createDataSyncMembershipWithChannelId(
                    channelId = channelId,
                    userId = userId,
                    classVersion = classVersion.toLong(),
                    id = membershipId,
                    status = status,
                    payload = value,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncMembership? ->
                        val membership = requireNotNull(it).toFields().toPNDataSyncMembership()
                        PNDataSyncCreateMembershipResult(CREATED, membership)
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : CreateMembership, PNFuture<PNDataSyncCreateMembershipResult> by future {}
    }

    override fun removeMembership(membershipId: String, ifMatch: String?): RemoveMembership {
        val check = DataSyncPlatformSupport.localCheckId(membershipId)
        val future = dataSyncFuture<PNDataSyncRemoveMembershipResult>(check) {
            { cb ->
                pubnub.removeDataSyncMembershipWithId(
                    id = membershipId,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessReturnValue(PNDataSyncRemoveMembershipResult(OK)),
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : RemoveMembership, PNFuture<PNDataSyncRemoveMembershipResult> by future {}
    }

    override fun getMemberships(
        channelId: String?,
        userId: String?,
        classVersion: Int?,
        filterFast: String?,
        filter: String?,
        sort: List<PNDataSyncSortField>,
        limit: Int?,
        cursor: String?,
    ): GetMemberships {
        val future = dataSyncFuture<PNDataSyncGetMembershipsResult>(DataSyncPlatformSupport.localCheckSort(sort)) {
            { cb ->
                pubnub.getDataSyncMembershipsWithChannelId(
                    channelId = channelId,
                    userId = userId,
                    classVersion = classVersion.toNSNumber(),
                    cursor = cursor,
                    limit = limit.toNSNumber(),
                    filterFast = filterFast,
                    filter = filter,
                    sort = sort.toApple(),
                    onSuccess = cb.onSuccessHandler2 { list: List<*>?, page: KMPDataSyncPage? ->
                        PNDataSyncGetMembershipsResult(OK, list.memberships(), page.toPNDataSyncPage())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetMemberships, PNFuture<PNDataSyncGetMembershipsResult> by future {}
    }

    override fun updateMembership(
        membershipId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateMembership {
        val check = DataSyncPlatformSupport.localCheckUpdate(membershipId, operations)
        val future = dataSyncFuture<PNDataSyncUpdateMembershipResult>(check) {
            val ops = appleDataSyncPatchOps("updateMembership", operations)
            return@dataSyncFuture { cb ->
                pubnub.updateDataSyncMembershipWithId(
                    id = membershipId,
                    operations = ops,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncMembership? ->
                        PNDataSyncUpdateMembershipResult(OK, requireNotNull(it).toFields().toPNDataSyncMembership())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : UpdateMembership, PNFuture<PNDataSyncUpdateMembershipResult> by future {}
    }

    override fun setMembership(
        membershipId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        channelId: String?,
        userId: String?,
    ): SetMembership {
        val check = DataSyncPlatformSupport.localCheckId(membershipId)
        val future = dataSyncFuture<PNDataSyncSetMembershipResult>(check) {
            requireSetSelectors("setMembership")
            val value = appleDataSyncWriteValue("setMembership", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.setDataSyncMembershipWithId(
                    membershipId = membershipId,
                    classVersion = classVersion.toLong(),
                    channelId = channelId,
                    userId = userId,
                    status = status,
                    payload = value,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncMembership? ->
                        val fields = requireNotNull(it).toFields()
                        PNDataSyncSetMembershipResult(AppleDataSyncStatus.forSet(fields), fields.toPNDataSyncMembership())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : SetMembership, PNFuture<PNDataSyncSetMembershipResult> by future {}
    }

    // ---------------------------------------------------------------- relationship

    override fun getRelationship(relationshipId: String): GetRelationship {
        val check = DataSyncPlatformSupport.localCheckId(relationshipId)
        val future = dataSyncFuture<PNDataSyncGetRelationshipResult>(check) {
            { cb ->
                pubnub.getDataSyncRelationshipWithId(
                    id = relationshipId,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncRelationship? ->
                        PNDataSyncGetRelationshipResult(OK, requireNotNull(it).toFields().toPNDataSyncRelationship())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetRelationship, PNFuture<PNDataSyncGetRelationshipResult> by future {}
    }

    override fun createRelationship(
        entityAId: String,
        entityBId: String,
        className: String,
        classVersion: Int,
        relationshipId: String?,
        status: String?,
        payload: Any?,
    ): CreateRelationship {
        val future = dataSyncFuture<PNDataSyncCreateRelationshipResult>(null) {
            val value = appleDataSyncWriteValue("createRelationship", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.createDataSyncRelationshipWithClassName(
                    className = className,
                    classVersion = classVersion.toLong(),
                    entityAId = entityAId,
                    entityBId = entityBId,
                    id = relationshipId,
                    status = status,
                    payload = value,
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncRelationship? ->
                        val relationship = requireNotNull(it).toFields().toPNDataSyncRelationship()
                        PNDataSyncCreateRelationshipResult(CREATED, relationship)
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : CreateRelationship, PNFuture<PNDataSyncCreateRelationshipResult> by future {}
    }

    override fun removeRelationship(relationshipId: String, ifMatch: String?): RemoveRelationship {
        val check = DataSyncPlatformSupport.localCheckId(relationshipId)
        val future = dataSyncFuture<PNDataSyncRemoveRelationshipResult>(check) {
            { cb ->
                pubnub.removeDataSyncRelationshipWithId(
                    id = relationshipId,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessReturnValue(PNDataSyncRemoveRelationshipResult(OK)),
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : RemoveRelationship, PNFuture<PNDataSyncRemoveRelationshipResult> by future {}
    }

    override fun getRelationships(
        className: String,
        entityAId: String?,
        entityBId: String?,
        classVersion: Int?,
        filterFast: String?,
        filter: String?,
        sort: List<PNDataSyncSortField>,
        limit: Int?,
        cursor: String?,
    ): GetRelationships {
        val check = DataSyncPlatformSupport.localCheckSort(sort)
        val future = dataSyncFuture<PNDataSyncGetRelationshipsResult>(check) {
            { cb ->
                pubnub.getDataSyncRelationshipsWithClassName(
                    className = className,
                    classVersion = classVersion.toNSNumber(),
                    entityAId = entityAId,
                    entityBId = entityBId,
                    cursor = cursor,
                    limit = limit.toNSNumber(),
                    filterFast = filterFast,
                    filter = filter,
                    sort = sort.toApple(),
                    onSuccess = cb.onSuccessHandler2 { list: List<*>?, page: KMPDataSyncPage? ->
                        PNDataSyncGetRelationshipsResult(OK, list.relationships(), page.toPNDataSyncPage())
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : GetRelationships, PNFuture<PNDataSyncGetRelationshipsResult> by future {}
    }

    override fun updateRelationship(
        relationshipId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateRelationship {
        val check = DataSyncPlatformSupport.localCheckUpdate(relationshipId, operations)
        val future = dataSyncFuture<PNDataSyncUpdateRelationshipResult>(check) {
            val ops = appleDataSyncPatchOps("updateRelationship", operations)
            return@dataSyncFuture { cb ->
                pubnub.updateDataSyncRelationshipWithId(
                    id = relationshipId,
                    operations = ops,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncRelationship? ->
                        val relationship = requireNotNull(it).toFields().toPNDataSyncRelationship()
                        PNDataSyncUpdateRelationshipResult(OK, relationship)
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : UpdateRelationship, PNFuture<PNDataSyncUpdateRelationshipResult> by future {}
    }

    override fun setRelationship(
        relationshipId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        entityAId: String?,
        entityBId: String?,
        className: String?,
    ): SetRelationship {
        val check = DataSyncPlatformSupport.localCheckId(relationshipId)
        val future = dataSyncFuture<PNDataSyncSetRelationshipResult>(check) {
            requireSetSelectors("setRelationship")
            val value = appleDataSyncWriteValue("setRelationship", payload, "payload")
            return@dataSyncFuture { cb ->
                pubnub.setDataSyncRelationshipWithId(
                    relationshipId = relationshipId,
                    classVersion = classVersion.toLong(),
                    className = className,
                    entityAId = entityAId,
                    entityBId = entityBId,
                    status = status,
                    payload = value,
                    ifMatchesEtag = ifMatch.ifMatchOrNull(),
                    onSuccess = cb.onSuccessHandler { it: KMPDataSyncRelationship? ->
                        val fields = requireNotNull(it).toFields()
                        val relationship = fields.toPNDataSyncRelationship()
                        PNDataSyncSetRelationshipResult(AppleDataSyncStatus.forSet(fields), relationship)
                    },
                    onFailure = cb.onFailureHandler()
                )
            }
        }
        return object : SetRelationship, PNFuture<PNDataSyncSetRelationshipResult> by future {}
    }
}
