package com.pubnub.api.endpoints.datasync.entity

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.entity.PNDataSyncSetEntityResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.setEntity` (upsert; `status` 201 created, 200 replaced). */
internal class SetEntityImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    SetEntity,
    PNFuture<PNDataSyncSetEntityResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.setEntity(it) },
        { PNDataSyncSetEntityResult(DataSyncJsResults.status(it), DataSyncJsResults.entity("setEntity", it.data)) },
    )
