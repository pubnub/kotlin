package com.pubnub.api.endpoints.datasync.channel

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncGetChannelResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getChannel`. */
internal class GetChannelImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetChannel,
    PNFuture<PNDataSyncGetChannelResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getChannel(it) },
        { PNDataSyncGetChannelResult(DataSyncJsResults.status(it), DataSyncJsResults.channel("getChannel", it.data)) },
    )
