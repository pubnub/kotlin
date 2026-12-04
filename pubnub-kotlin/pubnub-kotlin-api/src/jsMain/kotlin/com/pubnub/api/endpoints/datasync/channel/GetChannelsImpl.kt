package com.pubnub.api.endpoints.datasync.channel

import com.pubnub.api.datasync.DataSyncJsResults
import com.pubnub.api.datasync.DataSyncLocalFailure
import com.pubnub.api.datasync.dataSyncFuture
import com.pubnub.api.models.consumer.datasync.channel.PNDataSyncGetChannelsResult
import com.pubnub.kmp.PNFuture
import PubNub as PubNubJs

/** JS: npm `pubnub.dataSync.getChannels`. */
internal class GetChannelsImpl(pubnub: PubNubJs, check: DataSyncLocalFailure?, params: () -> dynamic) :
    GetChannels,
    PNFuture<PNDataSyncGetChannelsResult> by dataSyncFuture(
        check,
        params,
        { pubnub.dataSync.getChannels(it) },
        { response ->
            PNDataSyncGetChannelsResult(
                DataSyncJsResults.status(response),
                DataSyncJsResults.list(response) { DataSyncJsResults.channel("getChannels", it) },
                DataSyncJsResults.page(response),
            )
        },
    )
