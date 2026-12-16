package com.pubnub.api.endpoints.datasync.membership

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncUpdateMembershipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.updateMembership` (ordered `operations`). */
internal class UpdateMembershipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    UpdateMembership,
    PNFuture<PNDataSyncUpdateMembershipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.updateMembership(it) },
        { response ->
            PNDataSyncUpdateMembershipResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.membership("updateMembership", response.data),
            )
        },
    )
