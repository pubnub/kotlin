package com.pubnub.api.endpoints.datasync.relationship

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncUpdateRelationshipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.updateRelationship` (ordered `operations`). */
internal class UpdateRelationshipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    UpdateRelationship,
    PNFuture<PNDataSyncUpdateRelationshipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.updateRelationship(it) },
        { response ->
            PNDataSyncUpdateRelationshipResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.relationship("updateRelationship", response.data),
            )
        },
    )
