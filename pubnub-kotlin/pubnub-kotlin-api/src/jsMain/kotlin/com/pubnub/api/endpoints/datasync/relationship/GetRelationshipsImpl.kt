package com.pubnub.api.endpoints.datasync.relationship

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.relationship.PNDataSyncGetRelationshipsResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getRelationships`. */
internal class GetRelationshipsImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetRelationships,
    PNFuture<PNDataSyncGetRelationshipsResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getRelationships(it) },
        { response ->
            PNDataSyncGetRelationshipsResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.list(response) { DataSyncJsResults.relationship("getRelationships", it) },
                DataSyncJsResults.page(response),
            )
        },
    )
