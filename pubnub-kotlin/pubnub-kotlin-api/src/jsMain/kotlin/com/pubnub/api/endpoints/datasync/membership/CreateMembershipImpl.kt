package com.pubnub.api.endpoints.datasync.membership

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncCreateMembershipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.createMembership`. */
internal class CreateMembershipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    CreateMembership,
    PNFuture<PNDataSyncCreateMembershipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.createMembership(it) },
        { response ->
            PNDataSyncCreateMembershipResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.membership("createMembership", response.data),
            )
        },
    )
