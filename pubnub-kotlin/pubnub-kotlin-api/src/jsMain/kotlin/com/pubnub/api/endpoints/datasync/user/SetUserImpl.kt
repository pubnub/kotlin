package com.pubnub.api.endpoints.datasync.user

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncSetUserResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.setUser` (upsert; `status` 201 created, 200 replaced). */
internal class SetUserImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    SetUser,
    PNFuture<PNDataSyncSetUserResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.setUser(it) },
        { PNDataSyncSetUserResult(DataSyncJsResults.status(it), DataSyncJsResults.user("setUser", it.data)) },
    )
