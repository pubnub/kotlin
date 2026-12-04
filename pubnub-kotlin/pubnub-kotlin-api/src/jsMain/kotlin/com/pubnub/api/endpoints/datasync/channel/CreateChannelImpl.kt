package com.pubnub.api.endpoints.datasync.channel

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncCreateChannelResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.createChannel`. */
internal class CreateChannelImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    CreateChannel,
    PNFuture<PNDataSyncCreateChannelResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.createChannel(it) },
        { PNDataSyncCreateChannelResult(DataSyncJsResults.status(it), DataSyncJsResults.channel("createChannel", it.data)) },
    )
