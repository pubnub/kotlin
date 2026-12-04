package com.pubnub.api.endpoints.datasync.user

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncGetUsersResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getUsers`. */
internal class GetUsersImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetUsers,
    PNFuture<PNDataSyncGetUsersResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getUsers(it) },
        { response ->
            PNDataSyncGetUsersResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.list(response) { DataSyncJsResults.user("getUsers", it) },
                DataSyncJsResults.page(response),
            )
        },
    )
