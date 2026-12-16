package com.pubnub.api.endpoints.datasync.relationship

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncSetRelationshipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.setRelationship` (upsert; `status` 201 created, 200 replaced). */
internal class SetRelationshipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    SetRelationship,
    PNFuture<PNDataSyncSetRelationshipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.setRelationship(it) },
        { response ->
            PNDataSyncSetRelationshipResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.relationship("setRelationship", response.data),
            )
        },
    )
