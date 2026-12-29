package com.pubnub.api.integration

import com.pubnub.api.PubNub
import com.pubnub.api.callbacks.SubscribeCallback
import com.pubnub.api.crypto.CryptoModule
import com.pubnub.api.enums.PNStatusCategory
import com.pubnub.api.models.consumer.PNStatus
import com.pubnub.api.models.consumer.files.PNPublishFileMessageResult
import com.pubnub.api.models.consumer.pubsub.PNMessageResult
import com.pubnub.api.models.consumer.pubsub.files.PNFileEventResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class PublishFileMessageIntegrationTests : BaseIntegrationTest() {
    @Test
    fun canPublishFileMessage() {
        val publishFileMessageResult: PNPublishFileMessageResult = pubnub.publishFileMessage(
            channel = "whatever",
            fileName = "whatever",
            fileId = "whatever",
            message = "whatever",
            meta = "whatever",
            ttl = 1,
            shouldStore = true,
            customMessageType = "myCustom-Messag_e"
        ).sync()
        assertNotNull(publishFileMessageResult.timetoken)
    }

    @Test
    fun publishFileMessageAndReceiveOnListener() {
        val channelName = com.pubnub.test.CommonUtils.randomChannel()
        val fileName = "fileName_24channelName.txt"
        val messageSendFile = "This is a file message"
        val publishFileMessage = "This is a publishFileMessage"
        val customMessageType = "file-message"
        val content = "This is the file content"
        val receivedFileEventFromSendFile = java.util.concurrent.CountDownLatch(1)
        val receivedFileEventFromPublishFileMessage = java.util.concurrent.CountDownLatch(1)

        val channel = pubnub.channel(channelName)
        val subscription = channel.subscription()
        subscription.onFile = { pnFileEventResult ->
            println("Received file event: $pnFileEventResult")
            println("message: ${pnFileEventResult.message}")
            if (pnFileEventResult.message == messageSendFile) {
                println("-=o1")
                assertEquals(fileName, pnFileEventResult.file.name)
                receivedFileEventFromSendFile.countDown()
            }
            if (pnFileEventResult.message == publishFileMessage) {
                println("-=o2")
                assertEquals(fileName, pnFileEventResult.file.name)
                receivedFileEventFromPublishFileMessage.countDown()
            }
        }
        subscription.subscribe()
        Thread.sleep(1000)

        // 1. Upload a file using sendFile to get a real fileId and fileName
        val uploadResult = ByteArrayInputStream(content.toByteArray(Charsets.UTF_8)).use {
            pubnub.sendFile(
                channel = channelName,
                fileName = fileName,
                inputStream = it,
                message = messageSendFile,
                customMessageType = customMessageType
            ).sync()
        }
        val fileId = uploadResult.file.id
        assertNotNull(fileId)

        // 2. Use those values in publishFileMessage
        val publishFileMessageResult = pubnub.publishFileMessage(
            channel = channelName,
            fileName = fileName,
            fileId = fileId,
            message = publishFileMessage,
            customMessageType = customMessageType
        ).sync()
        assertNotNull(publishFileMessageResult.timetoken)

        // 3. Wait for both file events
        try {
            assertTrue(receivedFileEventFromSendFile.await(10, TimeUnit.SECONDS))
            assertTrue(receivedFileEventFromPublishFileMessage.await(10, TimeUnit.SECONDS))
        } finally {
            // Cleanup: delete the uploaded file
            pubnub.deleteFile(
                channel = channelName,
                fileName = fileName,
                fileId = fileId,
            ).sync()
        }
    }

    @Test
    fun undecryptableFileEventShouldNotDisconnectSubscriberWithoutCryptoModule() {
        undecryptableFileEventShouldNotDisconnectSubscriber(subscriberCryptoModule = null)
    }

    @Test
    fun undecryptableFileEventShouldNotDisconnectSubscriberWithDifferentKey() {
        undecryptableFileEventShouldNotDisconnectSubscriber(
            subscriberCryptoModule = CryptoModule.createAesCbcCryptoModule("subscriber-key", true),
        )
    }

    private fun undecryptableFileEventShouldNotDisconnectSubscriber(subscriberCryptoModule: CryptoModule?) {
        val channelName = com.pubnub.test.CommonUtils.randomChannel()
        val sender = createPubNub { cryptoModule = CryptoModule.createAesCbcCryptoModule("sender-key", true) }
        val subscriber = createPubNub { cryptoModule = subscriberCryptoModule }
        val connected = CountDownLatch(2)
        val senderReceivedFileEvent = CountDownLatch(1)
        val subscriberReceivedMessage = CountDownLatch(1)
        val unexpectedDisconnects = AtomicInteger()

        sender.addListener(
            object : SubscribeCallback() {
                override fun status(pubnub: PubNub, status: PNStatus) {
                    if (status.category == PNStatusCategory.PNConnectedCategory) {
                        connected.countDown()
                    }
                }

                override fun file(pubnub: PubNub, result: PNFileEventResult) {
                    senderReceivedFileEvent.countDown()
                }
            },
        )
        subscriber.addListener(
            object : SubscribeCallback() {
                override fun status(pubnub: PubNub, status: PNStatus) {
                    when (status.category) {
                        PNStatusCategory.PNConnectedCategory -> connected.countDown()
                        PNStatusCategory.PNUnexpectedDisconnectCategory -> unexpectedDisconnects.incrementAndGet()
                        else -> {}
                    }
                }

                override fun message(pubnub: PubNub, result: PNMessageResult) {
                    subscriberReceivedMessage.countDown()
                }
            },
        )
        sender.subscribe(channels = listOf(channelName))
        subscriber.subscribe(channels = listOf(channelName))
        assertTrue(connected.await(10, TimeUnit.SECONDS))

        sender.publishFileMessage(channel = channelName, fileName = "made-up-name", fileId = "made-up-id").sync()
        // proves that the server delivered the event the subscriber can't decrypt
        assertTrue(senderReceivedFileEvent.await(10, TimeUnit.SECONDS))

        subscriber.publish(channel = channelName, message = "after the file event").sync()

        assertTrue(subscriberReceivedMessage.await(10, TimeUnit.SECONDS))
        assertEquals(0, unexpectedDisconnects.get())
    }
}
