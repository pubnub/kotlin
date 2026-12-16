package com.pubnub.api.endpoints.datasync.membership

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncGetMembershipsResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getMemberships`. */
internal class GetMembershipsImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetMemberships,
    PNFuture<PNDataSyncGetMembershipsResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getMemberships(it) },
        { response ->
            PNDataSyncGetMembershipsResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.list(response) { DataSyncJsResults.membership("getMemberships", it) },
                DataSyncJsResults.page(response),
            )
        },
    )
