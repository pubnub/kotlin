package com.pubnub.api.endpoints.datasync.user

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.user.PNDataSyncUpdateUserResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.updateUser` (ordered `operations`). */
internal class UpdateUserImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    UpdateUser,
    PNFuture<PNDataSyncUpdateUserResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.updateUser(it) },
        { PNDataSyncUpdateUserResult(DataSyncJsResults.status(it), DataSyncJsResults.user("updateUser", it.data)) },
    )
