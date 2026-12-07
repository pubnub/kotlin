package com.pubnub.api.endpoints.datasync.relationship

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncRemoveRelationshipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.removeRelationship`. */
internal class RemoveRelationshipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    RemoveRelationship,
    PNFuture<PNDataSyncRemoveRelationshipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.removeRelationship(it) },
        { PNDataSyncRemoveRelationshipResult(DataSyncJsResults.status(it)) },
    )
