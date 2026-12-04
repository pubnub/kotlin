package com.pubnub.api.endpoints.datasync.membership

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncSetMembershipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.setMembership` (upsert; `status` 201 created, 200 replaced). */
internal class SetMembershipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    SetMembership,
    PNFuture<PNDataSyncSetMembershipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.setMembership(it) },
        { response ->
            PNDataSyncSetMembershipResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.membership("setMembership", response.data),
            )
        },
    )
