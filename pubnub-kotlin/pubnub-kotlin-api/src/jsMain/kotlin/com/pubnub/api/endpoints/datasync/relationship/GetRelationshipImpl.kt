package com.pubnub.api.endpoints.datasync.relationship

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncGetRelationshipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getRelationship`. */
internal class GetRelationshipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetRelationship,
    PNFuture<PNDataSyncGetRelationshipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getRelationship(it) },
        { response ->
            PNDataSyncGetRelationshipResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.relationship("getRelationship", response.data),
            )
        },
    )
