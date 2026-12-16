package com.pubnub.api.endpoints.datasync.channel

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncSetChannelResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.setChannel` (upsert; `status` 201 created, 200 replaced). */
internal class SetChannelImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    SetChannel,
    PNFuture<PNDataSyncSetChannelResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.setChannel(it) },
        { PNDataSyncSetChannelResult(DataSyncJsResults.status(it), DataSyncJsResults.channel("setChannel", it.data)) },
    )
