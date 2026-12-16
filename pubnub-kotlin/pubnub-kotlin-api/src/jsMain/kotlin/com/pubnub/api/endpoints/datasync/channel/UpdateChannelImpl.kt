package com.pubnub.api.endpoints.datasync.channel

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncUpdateChannelResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.updateChannel` (ordered `operations`). */
internal class UpdateChannelImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    UpdateChannel,
    PNFuture<PNDataSyncUpdateChannelResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.updateChannel(it) },
        { PNDataSyncUpdateChannelResult(DataSyncJsResults.status(it), DataSyncJsResults.channel("updateChannel", it.data)) },
    )
