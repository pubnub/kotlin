package com.pubnub.api.endpoints.datasync.entity

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncRemoveEntityResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.removeEntity`. */
internal class RemoveEntityImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    RemoveEntity,
    PNFuture<PNDataSyncRemoveEntityResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.removeEntity(it) },
        { PNDataSyncRemoveEntityResult(DataSyncJsResults.status(it)) },
    )
