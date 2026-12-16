package com.pubnub.api.endpoints.datasync.entity

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncGetEntityResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getEntity`. */
internal class GetEntityImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetEntity,
    PNFuture<PNDataSyncGetEntityResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getEntity(it) },
        { PNDataSyncGetEntityResult(DataSyncJsResults.status(it), DataSyncJsResults.entity("getEntity", it.data)) },
    )
