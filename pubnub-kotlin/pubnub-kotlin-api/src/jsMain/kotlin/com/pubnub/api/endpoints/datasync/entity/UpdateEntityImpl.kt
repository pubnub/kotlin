package com.pubnub.api.endpoints.datasync.entity

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncUpdateEntityResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.updateEntity` (ordered `operations`). */
internal class UpdateEntityImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    UpdateEntity,
    PNFuture<PNDataSyncUpdateEntityResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.updateEntity(it) },
        { PNDataSyncUpdateEntityResult(DataSyncJsResults.status(it), DataSyncJsResults.entity("updateEntity", it.data)) },
    )
