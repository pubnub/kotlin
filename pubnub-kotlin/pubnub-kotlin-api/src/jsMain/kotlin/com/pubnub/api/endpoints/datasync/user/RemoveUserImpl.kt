package com.pubnub.api.endpoints.datasync.user

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncRemoveUserResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.removeUser`. */
internal class RemoveUserImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    RemoveUser,
    PNFuture<PNDataSyncRemoveUserResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.removeUser(it) },
        { PNDataSyncRemoveUserResult(DataSyncJsResults.status(it)) },
    )
