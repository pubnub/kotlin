package com.pubnub.api.datasync

import com.pubnub.api.EndpointImpl
import com.pubnub.api.endpoints.datasync.channel.CreateChannel
import com.pubnub.api.endpoints.datasync.channel.CreateChannelImpl
import com.pubnub.api.endpoints.datasync.channel.GetChannel
import com.pubnub.api.endpoints.datasync.channel.GetChannelImpl
import com.pubnub.api.endpoints.datasync.channel.GetChannels
import com.pubnub.api.endpoints.datasync.channel.GetChannelsImpl
import com.pubnub.api.endpoints.datasync.channel.RemoveChannel
import com.pubnub.api.endpoints.datasync.channel.RemoveChannelImpl
import com.pubnub.api.endpoints.datasync.channel.SetChannel
import com.pubnub.api.endpoints.datasync.channel.SetChannelImpl
import com.pubnub.api.endpoints.datasync.channel.UpdateChannel
import com.pubnub.api.endpoints.datasync.channel.UpdateChannelImpl
import com.pubnub.api.endpoints.datasync.entity.CreateEntity
import com.pubnub.api.endpoints.datasync.entity.CreateEntityImpl
import com.pubnub.api.endpoints.datasync.entity.GetEntities
import com.pubnub.api.endpoints.datasync.entity.GetEntitiesImpl
import com.pubnub.api.endpoints.datasync.entity.GetEntity
import com.pubnub.api.endpoints.datasync.entity.GetEntityImpl
import com.pubnub.api.endpoints.datasync.entity.RemoveEntity
import com.pubnub.api.endpoints.datasync.entity.RemoveEntityImpl
import com.pubnub.api.endpoints.datasync.entity.SetEntity
import com.pubnub.api.endpoints.datasync.entity.SetEntityImpl
import com.pubnub.api.endpoints.datasync.entity.UpdateEntity
import com.pubnub.api.endpoints.datasync.entity.UpdateEntityImpl
import com.pubnub.api.endpoints.datasync.membership.CreateMembership
import com.pubnub.api.endpoints.datasync.membership.CreateMembershipImpl
import com.pubnub.api.endpoints.datasync.membership.GetMembership
import com.pubnub.api.endpoints.datasync.membership.GetMembershipImpl
import com.pubnub.api.endpoints.datasync.membership.GetMemberships
import com.pubnub.api.endpoints.datasync.membership.GetMembershipsImpl
import com.pubnub.api.endpoints.datasync.membership.RemoveMembership
import com.pubnub.api.endpoints.datasync.membership.RemoveMembershipImpl
import com.pubnub.api.endpoints.datasync.membership.SetMembership
import com.pubnub.api.endpoints.datasync.membership.SetMembershipImpl
import com.pubnub.api.endpoints.datasync.membership.UpdateMembership
import com.pubnub.api.endpoints.datasync.membership.UpdateMembershipImpl
import com.pubnub.api.endpoints.datasync.relationship.CreateRelationship
import com.pubnub.api.endpoints.datasync.relationship.CreateRelationshipImpl
import com.pubnub.api.endpoints.datasync.relationship.GetRelationship
import com.pubnub.api.endpoints.datasync.relationship.GetRelationshipImpl
import com.pubnub.api.endpoints.datasync.relationship.GetRelationships
import com.pubnub.api.endpoints.datasync.relationship.GetRelationshipsImpl
import com.pubnub.api.endpoints.datasync.relationship.RemoveRelationship
import com.pubnub.api.endpoints.datasync.relationship.RemoveRelationshipImpl
import com.pubnub.api.endpoints.datasync.relationship.SetRelationship
import com.pubnub.api.endpoints.datasync.relationship.SetRelationshipImpl
import com.pubnub.api.endpoints.datasync.relationship.UpdateRelationship
import com.pubnub.api.endpoints.datasync.relationship.UpdateRelationshipImpl
import com.pubnub.api.endpoints.datasync.user.CreateUser
import com.pubnub.api.endpoints.datasync.user.CreateUserImpl
import com.pubnub.api.endpoints.datasync.user.GetUser
import com.pubnub.api.endpoints.datasync.user.GetUserImpl
import com.pubnub.api.endpoints.datasync.user.GetUsers
import com.pubnub.api.endpoints.datasync.user.GetUsersImpl
import com.pubnub.api.endpoints.datasync.user.RemoveUser
import com.pubnub.api.endpoints.datasync.user.RemoveUserImpl
import com.pubnub.api.endpoints.datasync.user.SetUser
import com.pubnub.api.endpoints.datasync.user.SetUserImpl
import com.pubnub.api.endpoints.datasync.user.UpdateUser
import com.pubnub.api.endpoints.datasync.user.UpdateUserImpl
import com.pubnub.api.models.consumer.datasync.PNDataSyncClassLevel
import com.pubnub.api.models.consumer.datasync.PNDataSyncSortField
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import com.pubnub.kmp.PNFuture
import com.pubnub.kmp.asFuture
import kotlin.js.Promise
import PubNub as PubNubJs

/**
 * The JS (npm `pubnub` 14.1.0) DataSync implementation. Each op runs the JVM-parity local checks
 * ([DataSyncPlatformSupport]) and builds its npm parameters ([DataSyncJsParams]) before any I/O; a failure there is
 * returned as a failed future (`statusCode = 0`, typed `cause`). The npm call and the result mapping live in the
 * per-op `*Impl` classes.
 *
 * KMP-only behavior. The public KDoc describes JVM only, because KMP is used internally (Kotlin Chat SDK). Where JS
 * differs from JVM:
 * - Writes (`payload`, patch `value`): only JSON-representable values ([DataSyncJsonValues]). A `Long` outside
 *   ±(2^53 - 1) fails before I/O. Null map values are omitted, as on JVM. A `null` patch value is sent as JSON `null`
 *   (JVM omits the key), and the server accepts both.
 * - Reads: numbers come back as JS numbers, so read them with `(v as Number).toLong()` / `.toDouble()`, not `as Int` /
 *   `is Double`. An integer outside the safe range has already been rounded by `JSON.parse`, and a warning is logged
 *   (`fromDataSyncJs`).
 * - An unknown patch `op` is rejected by npm validation before I/O (JVM gets HTTP 400 from the server).
 * - A malformed realtime event is dropped and logged with `console.warn` once per `(type, event)` per listener or
 *   subscription (`safeDataSync`). JVM logs every drop at debug level.
 */
internal class DataSyncImpl(private val pubnub: PubNubJs) : DataSync {
    override fun getEntity(entityId: String): GetEntity =
        GetEntityImpl(pubnub, DataSyncPlatformSupport.localCheckId(entityId)) { DataSyncJsParams.id(entityId) }

    override fun createEntity(
        className: String,
        classVersion: Int,
        classLevel: PNDataSyncClassLevel?,
        entityId: String?,
        status: String?,
        payload: Any?,
    ): CreateEntity =
        CreateEntityImpl(pubnub, null) {
            DataSyncJsParams.entityWrite("createEntity", entityId, className, classLevel, classVersion, status, payload)
        }

    override fun removeEntity(entityId: String, ifMatch: String?): RemoveEntity =
        RemoveEntityImpl(pubnub, DataSyncPlatformSupport.localCheckId(entityId)) {
            DataSyncJsParams.remove(entityId, ifMatch)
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
    ): GetEntities =
        GetEntitiesImpl(pubnub, DataSyncPlatformSupport.localCheckSort(sort)) {
            DataSyncJsParams.list(className, classVersion, classLevel, filterFast, filter, sort, limit, cursor)
        }

    override fun updateEntity(
        entityId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateEntity =
        UpdateEntityImpl(pubnub, DataSyncPlatformSupport.localCheckUpdate(entityId, operations)) {
            DataSyncJsParams.update("updateEntity", entityId, operations, ifMatch)
        }

    override fun setEntity(
        entityId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
    ): SetEntity =
        SetEntityImpl(pubnub, DataSyncPlatformSupport.localCheckId(entityId)) {
            DataSyncJsParams.entityWrite("setEntity", entityId, className, classLevel, classVersion, status, payload, ifMatch)
        }

    override fun getUser(userId: String): GetUser =
        GetUserImpl(pubnub, DataSyncPlatformSupport.localCheckId(userId)) { DataSyncJsParams.id(userId) }

    override fun createUser(
        classVersion: Int,
        userId: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
        status: String?,
        payload: Any?,
    ): CreateUser =
        CreateUserImpl(pubnub, null) {
            DataSyncJsParams.entityWrite("createUser", userId, className, classLevel, classVersion, status, payload)
        }

    override fun removeUser(userId: String, ifMatch: String?): RemoveUser =
        RemoveUserImpl(pubnub, DataSyncPlatformSupport.localCheckId(userId)) { DataSyncJsParams.remove(userId, ifMatch) }

    override fun getUsers(
        className: String?,
        classVersion: Int?,
        classLevel: PNDataSyncClassLevel?,
        filterFast: String?,
        filter: String?,
        sort: List<PNDataSyncSortField>,
        limit: Int?,
        cursor: String?,
    ): GetUsers =
        GetUsersImpl(pubnub, DataSyncPlatformSupport.localCheckSort(sort)) {
            DataSyncJsParams.list(className, classVersion, classLevel, filterFast, filter, sort, limit, cursor)
        }

    override fun updateUser(
        userId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateUser =
        UpdateUserImpl(pubnub, DataSyncPlatformSupport.localCheckUpdate(userId, operations)) {
            DataSyncJsParams.update("updateUser", userId, operations, ifMatch)
        }

    override fun setUser(
        userId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
    ): SetUser =
        SetUserImpl(pubnub, DataSyncPlatformSupport.localCheckId(userId)) {
            DataSyncJsParams.entityWrite("setUser", userId, className, classLevel, classVersion, status, payload, ifMatch)
        }

    override fun getChannel(channelId: String): GetChannel =
        GetChannelImpl(pubnub, DataSyncPlatformSupport.localCheckId(channelId)) { DataSyncJsParams.id(channelId) }

    override fun createChannel(
        classVersion: Int,
        channelId: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
        status: String?,
        payload: Any?,
    ): CreateChannel =
        CreateChannelImpl(pubnub, null) {
            DataSyncJsParams.entityWrite("createChannel", channelId, className, classLevel, classVersion, status, payload)
        }

    override fun removeChannel(channelId: String, ifMatch: String?): RemoveChannel =
        RemoveChannelImpl(pubnub, DataSyncPlatformSupport.localCheckId(channelId)) {
            DataSyncJsParams.remove(channelId, ifMatch)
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
    ): GetChannels =
        GetChannelsImpl(pubnub, DataSyncPlatformSupport.localCheckSort(sort)) {
            DataSyncJsParams.list(className, classVersion, classLevel, filterFast, filter, sort, limit, cursor)
        }

    override fun updateChannel(
        channelId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateChannel =
        UpdateChannelImpl(pubnub, DataSyncPlatformSupport.localCheckUpdate(channelId, operations)) {
            DataSyncJsParams.update("updateChannel", channelId, operations, ifMatch)
        }

    override fun setChannel(
        channelId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
    ): SetChannel =
        SetChannelImpl(pubnub, DataSyncPlatformSupport.localCheckId(channelId)) {
            DataSyncJsParams.entityWrite(
                "setChannel",
                channelId,
                className,
                classLevel,
                classVersion,
                status,
                payload,
                ifMatch
            )
        }

    override fun getMembership(membershipId: String): GetMembership =
        GetMembershipImpl(pubnub, DataSyncPlatformSupport.localCheckId(membershipId)) {
            DataSyncJsParams.id(membershipId)
        }

    override fun createMembership(
        channelId: String,
        userId: String,
        classVersion: Int,
        membershipId: String?,
        status: String?,
        payload: Any?,
    ): CreateMembership =
        CreateMembershipImpl(pubnub, null) {
            DataSyncJsParams.membershipWrite(
                "createMembership",
                membershipId,
                channelId,
                userId,
                classVersion,
                status,
                payload
            )
        }

    override fun removeMembership(membershipId: String, ifMatch: String?): RemoveMembership =
        RemoveMembershipImpl(pubnub, DataSyncPlatformSupport.localCheckId(membershipId)) {
            DataSyncJsParams.remove(membershipId, ifMatch)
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
    ): GetMemberships =
        GetMembershipsImpl(pubnub, DataSyncPlatformSupport.localCheckSort(sort)) {
            DataSyncJsParams.list(
                classVersion = classVersion,
                filterFast = filterFast,
                filter = filter,
                sort = sort,
                limit = limit,
                cursor = cursor,
            ) { p ->
                channelId?.let { p.channelId = it }
                userId?.let { p.userId = it }
            }
        }

    override fun updateMembership(
        membershipId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateMembership =
        UpdateMembershipImpl(pubnub, DataSyncPlatformSupport.localCheckUpdate(membershipId, operations)) {
            DataSyncJsParams.update("updateMembership", membershipId, operations, ifMatch)
        }

    override fun setMembership(
        membershipId: String,
        classVersion: Int,
        status: String?,
        payload: Any?,
        ifMatch: String?,
        channelId: String?,
        userId: String?,
    ): SetMembership =
        SetMembershipImpl(pubnub, DataSyncPlatformSupport.localCheckId(membershipId)) {
            DataSyncJsParams.membershipWrite(
                "setMembership",
                membershipId,
                channelId,
                userId,
                classVersion,
                status,
                payload,
                ifMatch
            )
        }

    override fun getRelationship(relationshipId: String): GetRelationship =
        GetRelationshipImpl(pubnub, DataSyncPlatformSupport.localCheckId(relationshipId)) {
            DataSyncJsParams.id(relationshipId)
        }

    override fun createRelationship(
        entityAId: String,
        entityBId: String,
        className: String,
        classVersion: Int,
        relationshipId: String?,
        status: String?,
        payload: Any?,
    ): CreateRelationship =
        CreateRelationshipImpl(pubnub, null) {
            DataSyncJsParams.relationshipWrite(
                "createRelationship",
                relationshipId,
                className,
                entityAId,
                entityBId,
                classVersion,
                status,
                payload
            )
        }

    override fun removeRelationship(relationshipId: String, ifMatch: String?): RemoveRelationship =
        RemoveRelationshipImpl(pubnub, DataSyncPlatformSupport.localCheckId(relationshipId)) {
            DataSyncJsParams.remove(relationshipId, ifMatch)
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
    ): GetRelationships =
        GetRelationshipsImpl(pubnub, DataSyncPlatformSupport.localCheckSort(sort)) {
            DataSyncJsParams.list(
                className = className,
                classVersion = classVersion,
                filterFast = filterFast,
                filter = filter,
                sort = sort,
                limit = limit,
                cursor = cursor,
            ) { p ->
                entityAId?.let { p.entityAId = it }
                entityBId?.let { p.entityBId = it }
            }
        }

    override fun updateRelationship(
        relationshipId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateRelationship =
        UpdateRelationshipImpl(pubnub, DataSyncPlatformSupport.localCheckUpdate(relationshipId, operations)) {
            DataSyncJsParams.update("updateRelationship", relationshipId, operations, ifMatch)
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
    ): SetRelationship =
        SetRelationshipImpl(pubnub, DataSyncPlatformSupport.localCheckId(relationshipId)) {
            DataSyncJsParams.relationshipWrite(
                "setRelationship",
                relationshipId,
                className,
                entityAId,
                entityBId,
                classVersion,
                status,
                payload,
                ifMatch
            )
        }
}

/**
 * The future behind every JS DataSync op: [check] (a JVM-parity local check) and [params] (which may throw
 * [IllegalArgumentException] for a value that can't be sent) run before any I/O; a failure is returned as a failed
 * future with `statusCode = 0`. Otherwise [request] goes to npm and [mapping] reads the response; npm rejections and
 * mapping errors become failures through [EndpointImpl].
 */
internal fun <R> dataSyncFuture(
    check: DataSyncLocalFailure?,
    params: () -> dynamic,
    request: (dynamic) -> Promise<dynamic>,
    mapping: (dynamic) -> R,
): PNFuture<R> {
    if (check != null) {
        return check.toException().asFuture()
    }
    return try {
        val built: dynamic = params()
        EndpointImpl<dynamic, R>(promiseFactory = { request(built) }, responseMapping = mapping)
    } catch (e: IllegalArgumentException) {
        DataSyncPlatformSupport.preIoFailure(e).asFuture()
    }
}
