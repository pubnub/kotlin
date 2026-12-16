package com.pubnub.api.endpoints.datasync.relationship

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncCreateRelationshipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.createRelationship`. */
internal class CreateRelationshipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    CreateRelationship,
    PNFuture<PNDataSyncCreateRelationshipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.createRelationship(it) },
        { response ->
            PNDataSyncCreateRelationshipResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.relationship("createRelationship", response.data),
            )
        },
    )
