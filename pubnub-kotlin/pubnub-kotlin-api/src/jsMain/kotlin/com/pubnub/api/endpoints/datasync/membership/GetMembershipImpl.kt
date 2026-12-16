package com.pubnub.api.endpoints.datasync.membership

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncGetMembershipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getMembership`. */
internal class GetMembershipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetMembership,
    PNFuture<PNDataSyncGetMembershipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getMembership(it) },
        { response ->
            PNDataSyncGetMembershipResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.membership("getMembership", response.data),
            )
        },
    )
