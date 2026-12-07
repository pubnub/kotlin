package com.pubnub.api.endpoints.datasync.entity

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncGetEntitiesResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getEntities`. */
internal class GetEntitiesImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetEntities,
    PNFuture<PNDataSyncGetEntitiesResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getEntities(it) },
        { response ->
            PNDataSyncGetEntitiesResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.list(response) { DataSyncJsResults.entity("getEntities", it) },
                DataSyncJsResults.page(response),
            )
        },
    )
