package com.pubnub.internal.datasync

import com.pubnub.api.datasync.DataSync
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
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import com.pubnub.internal.PubNubImpl
import com.pubnub.internal.endpoints.datasync.channel.CreateChannelEndpoint
import com.pubnub.internal.endpoints.datasync.channel.GetChannelEndpoint
import com.pubnub.internal.endpoints.datasync.channel.GetChannelsEndpoint
import com.pubnub.internal.endpoints.datasync.channel.RemoveChannelEndpoint
import com.pubnub.internal.endpoints.datasync.channel.SetChannelEndpoint
import com.pubnub.internal.endpoints.datasync.channel.UpdateChannelEndpoint
import com.pubnub.internal.endpoints.datasync.entity.CreateEntityEndpoint
import com.pubnub.internal.endpoints.datasync.entity.GetEntitiesEndpoint
import com.pubnub.internal.endpoints.datasync.entity.GetEntityEndpoint
import com.pubnub.internal.endpoints.datasync.entity.RemoveEntityEndpoint
import com.pubnub.internal.endpoints.datasync.entity.SetEntityEndpoint
import com.pubnub.internal.endpoints.datasync.entity.UpdateEntityEndpoint
import com.pubnub.internal.endpoints.datasync.membership.CreateMembershipEndpoint
import com.pubnub.internal.endpoints.datasync.membership.GetMembershipEndpoint
import com.pubnub.internal.endpoints.datasync.membership.GetMembershipsEndpoint
import com.pubnub.internal.endpoints.datasync.membership.RemoveMembershipEndpoint
import com.pubnub.internal.endpoints.datasync.membership.SetMembershipEndpoint
import com.pubnub.internal.endpoints.datasync.membership.UpdateMembershipEndpoint
import com.pubnub.internal.endpoints.datasync.relationship.CreateRelationshipEndpoint
import com.pubnub.internal.endpoints.datasync.relationship.GetRelationshipEndpoint
import com.pubnub.internal.endpoints.datasync.relationship.GetRelationshipsEndpoint
import com.pubnub.internal.endpoints.datasync.relationship.RemoveRelationshipEndpoint
import com.pubnub.internal.endpoints.datasync.relationship.SetRelationshipEndpoint
import com.pubnub.internal.endpoints.datasync.relationship.UpdateRelationshipEndpoint
import com.pubnub.internal.endpoints.datasync.user.CreateUserEndpoint
import com.pubnub.internal.endpoints.datasync.user.GetUserEndpoint
import com.pubnub.internal.endpoints.datasync.user.GetUsersEndpoint
import com.pubnub.internal.endpoints.datasync.user.RemoveUserEndpoint
import com.pubnub.internal.endpoints.datasync.user.SetUserEndpoint
import com.pubnub.internal.endpoints.datasync.user.UpdateUserEndpoint

class DataSyncImpl(private val pubnub: PubNubImpl) : DataSync {
    override fun getEntity(entityId: String): GetEntity {
        return GetEntityEndpoint(pubnub, entityId)
    }

    override fun createEntity(
        className: String,
        classVersion: Int,
        classLevel: PNDataSyncClassLevel?,
        entityId: String?,
        status: String?,
        payload: Any?,
    ): CreateEntity {
        return CreateEntityEndpoint(
            pubnub = pubnub,
            className = className,
            classVersion = classVersion,
            classLevel = classLevel,
            entityId = entityId,
            status = status,
            payload = payload,
        )
    }

    override fun removeEntity(entityId: String, ifMatch: String?): RemoveEntity {
        return RemoveEntityEndpoint(pubnub, entityId, ifMatch)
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
        return GetEntitiesEndpoint(
            pubnub = pubnub,
            className = className,
            classVersion = classVersion,
            classLevel = classLevel,
            filterFast = filterFast,
            filter = filter,
            sort = sort,
            limit = limit,
            cursor = cursor,
        )
    }

    override fun updateEntity(
        entityId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateEntity {
        return UpdateEntityEndpoint(pubnub, entityId, operations, ifMatch)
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
        return SetEntityEndpoint(
            pubnub = pubnub,
            entityId = entityId,
            classVersion = classVersion,
            status = status,
            payload = payload,
            ifMatch = ifMatch,
            className = className,
            classLevel = classLevel,
        )
    }

    override fun getUser(userId: String): GetUser {
        return GetUserEndpoint(pubnub, userId)
    }

    override fun createUser(
        classVersion: Int,
        userId: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
        status: String?,
        payload: Any?,
    ): CreateUser {
        return CreateUserEndpoint(
            pubnub = pubnub,
            className = className,
            classVersion = classVersion,
            classLevel = classLevel,
            userId = userId,
            status = status,
            payload = payload,
        )
    }

    override fun removeUser(userId: String, ifMatch: String?): RemoveUser {
        return RemoveUserEndpoint(pubnub, userId, ifMatch)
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
        return GetUsersEndpoint(
            pubnub = pubnub,
            className = className,
            classVersion = classVersion,
            classLevel = classLevel,
            filterFast = filterFast,
            filter = filter,
            sort = sort,
            limit = limit,
            cursor = cursor,
        )
    }

    override fun updateUser(
        userId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateUser {
        return UpdateUserEndpoint(pubnub, userId, operations, ifMatch)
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
        return SetUserEndpoint(
            pubnub = pubnub,
            userId = userId,
            classVersion = classVersion,
            status = status,
            payload = payload,
            ifMatch = ifMatch,
            className = className,
            classLevel = classLevel,
        )
    }

    override fun getChannel(channelId: String): GetChannel {
        return GetChannelEndpoint(pubnub, channelId)
    }

    override fun createChannel(
        classVersion: Int,
        channelId: String?,
        className: String?,
        classLevel: PNDataSyncClassLevel?,
        status: String?,
        payload: Any?,
    ): CreateChannel {
        return CreateChannelEndpoint(
            pubnub = pubnub,
            className = className,
            classVersion = classVersion,
            classLevel = classLevel,
            channelId = channelId,
            status = status,
            payload = payload,
        )
    }

    override fun removeChannel(channelId: String, ifMatch: String?): RemoveChannel {
        return RemoveChannelEndpoint(pubnub, channelId, ifMatch)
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
        return GetChannelsEndpoint(
            pubnub = pubnub,
            className = className,
            classVersion = classVersion,
            classLevel = classLevel,
            filterFast = filterFast,
            filter = filter,
            sort = sort,
            limit = limit,
            cursor = cursor,
        )
    }

    override fun updateChannel(
        channelId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateChannel {
        return UpdateChannelEndpoint(pubnub, channelId, operations, ifMatch)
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
        return SetChannelEndpoint(
            pubnub = pubnub,
            channelId = channelId,
            classVersion = classVersion,
            status = status,
            payload = payload,
            ifMatch = ifMatch,
            className = className,
            classLevel = classLevel,
        )
    }

    override fun getMembership(membershipId: String): GetMembership {
        return GetMembershipEndpoint(pubnub, membershipId)
    }

    override fun createMembership(
        channelId: String,
        userId: String,
        classVersion: Int,
        membershipId: String?,
        status: String?,
        payload: Any?,
    ): CreateMembership {
        return CreateMembershipEndpoint(
            pubnub = pubnub,
            channelId = channelId,
            userId = userId,
            classVersion = classVersion,
            membershipId = membershipId,
            status = status,
            payload = payload,
        )
    }

    override fun removeMembership(membershipId: String, ifMatch: String?): RemoveMembership {
        return RemoveMembershipEndpoint(pubnub, membershipId, ifMatch)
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
        return GetMembershipsEndpoint(
            pubnub = pubnub,
            channelId = channelId,
            userId = userId,
            classVersion = classVersion,
            filterFast = filterFast,
            filter = filter,
            sort = sort,
            limit = limit,
            cursor = cursor,
        )
    }

    override fun updateMembership(
        membershipId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateMembership {
        return UpdateMembershipEndpoint(pubnub, membershipId, operations, ifMatch)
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
        return SetMembershipEndpoint(
            pubnub = pubnub,
            membershipId = membershipId,
            classVersion = classVersion,
            status = status,
            payload = payload,
            ifMatch = ifMatch,
            channelId = channelId,
            userId = userId,
        )
    }

    override fun getRelationship(relationshipId: String): GetRelationship {
        return GetRelationshipEndpoint(pubnub, relationshipId)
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
        return CreateRelationshipEndpoint(
            pubnub = pubnub,
            entityAId = entityAId,
            entityBId = entityBId,
            className = className,
            classVersion = classVersion,
            relationshipId = relationshipId,
            status = status,
            payload = payload,
        )
    }

    override fun removeRelationship(relationshipId: String, ifMatch: String?): RemoveRelationship {
        return RemoveRelationshipEndpoint(pubnub, relationshipId, ifMatch)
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
        return GetRelationshipsEndpoint(
            pubnub = pubnub,
            className = className,
            entityAId = entityAId,
            entityBId = entityBId,
            classVersion = classVersion,
            filterFast = filterFast,
            filter = filter,
            sort = sort,
            limit = limit,
            cursor = cursor,
        )
    }

    override fun updateRelationship(
        relationshipId: String,
        operations: List<PNJsonPatchOperation>,
        ifMatch: String?,
    ): UpdateRelationship {
        return UpdateRelationshipEndpoint(pubnub, relationshipId, operations, ifMatch)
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
        return SetRelationshipEndpoint(
            pubnub = pubnub,
            relationshipId = relationshipId,
            classVersion = classVersion,
            status = status,
            payload = payload,
            ifMatch = ifMatch,
            entityAId = entityAId,
            entityBId = entityBId,
            className = className,
        )
    }
}
