package com.pubnub.api.endpoints.datasync.user

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncCreateUserResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.createUser`. */
internal class CreateUserImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    CreateUser,
    PNFuture<PNDataSyncCreateUserResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.createUser(it) },
        { PNDataSyncCreateUserResult(DataSyncJsResults.status(it), DataSyncJsResults.user("createUser", it.data)) },
    )
