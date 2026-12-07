package com.pubnub.api.endpoints.datasync.membership

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.membership.PNDataSyncRemoveMembershipResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.removeMembership`. */
internal class RemoveMembershipImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    RemoveMembership,
    PNFuture<PNDataSyncRemoveMembershipResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.removeMembership(it) },
        { PNDataSyncRemoveMembershipResult(DataSyncJsResults.status(it)) },
    )
