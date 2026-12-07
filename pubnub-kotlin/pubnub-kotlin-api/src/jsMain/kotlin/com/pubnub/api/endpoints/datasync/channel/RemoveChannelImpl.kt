package com.pubnub.api.endpoints.datasync.channel

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncRemoveChannelResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.removeChannel`. */
internal class RemoveChannelImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    RemoveChannel,
    PNFuture<PNDataSyncRemoveChannelResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.removeChannel(it) },
        { PNDataSyncRemoveChannelResult(DataSyncJsResults.status(it)) },
    )
