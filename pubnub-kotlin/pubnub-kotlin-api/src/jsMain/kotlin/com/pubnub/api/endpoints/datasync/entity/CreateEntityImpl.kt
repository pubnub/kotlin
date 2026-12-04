package com.pubnub.api.endpoints.datasync.entity

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncCreateEntityResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.createEntity`. */
internal class CreateEntityImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    CreateEntity,
    PNFuture<PNDataSyncCreateEntityResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.createEntity(it) },
        { PNDataSyncCreateEntityResult(DataSyncJsResults.status(it), DataSyncJsResults.entity("createEntity", it.data)) },
    )
