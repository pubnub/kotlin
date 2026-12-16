package com.pubnub.api.endpoints.datasync.user

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncGetUserResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getUser`. */
internal class GetUserImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetUser,
    PNFuture<PNDataSyncGetUserResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getUser(it) },
        { PNDataSyncGetUserResult(DataSyncJsResults.status(it), DataSyncJsResults.user("getUser", it.data)) },
    )
