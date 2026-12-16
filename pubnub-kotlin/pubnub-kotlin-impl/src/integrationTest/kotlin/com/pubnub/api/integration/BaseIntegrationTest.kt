package com.pubnub.api.integration

import com.pubnub.api.PubNub
import com.pubnub.api.UserId
import com.pubnub.api.retry.RetryConfiguration
import com.pubnub.api.v2.PNConfiguration
import com.pubnub.test.Keys
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.After
import org.junit.Before
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import java.util.UUID

abstract class BaseIntegrationTest {
    val pubnub: PubNub by lazy { createPubNub() }
    val server: PubNub by lazy { createServer() }
    var clientConfig: PNConfiguration.Builder.() -> Unit = {}

    val serverConfig = PNConfiguration.builder(UserId("server-${UUID.randomUUID()}"), Keys.pamSubKey)

    private var mGuestClients = mutableListOf<PubNub>()

    @Before
    @BeforeEach
    fun before() {
        onPrePubnub()
        onBefore()
    }

    @After
    @AfterEach
    fun after() {
        onAfter()
        for (guestClient in mGuestClients) {
            destroyClient(guestClient)
        }
        mGuestClients.clear()
    }

    protected fun createPubNub(action: PNConfiguration.Builder.() -> Unit): PubNub {
        var pnConfiguration = provideStagingConfiguration(action)
        if (pnConfiguration == null) {
            pnConfiguration = getBasicPnConfiguration().apply(action).build()
        }
        val pubNub = PubNub.create(pnConfiguration)
        registerGuestClient(pubNub)
        return pubNub
    }

    private fun createPubNub(): PubNub {
        var pnConfiguration = provideStagingConfiguration()
        if (pnConfiguration == null) {
            pnConfiguration = getBasicPnConfiguration().apply(clientConfig).build()
        }
        val pubNub = PubNub.create(pnConfiguration)
        registerGuestClient(pubNub)
        return pubNub
    }

//    protected fun createPubNub(config: PNConfiguration): PubNub {
//        val pubNub = PubNub.create(config)
//        registerGuestClient(pubNub)
//        return pubNub
//    }

    protected fun createServer(action: PNConfiguration.Builder.() -> Unit = {}): PubNub {
        val pubNub = PubNub.create(getServerPnConfiguration(action))
        registerGuestClient(pubNub)
        return pubNub
    }

    /**
     * A client that lives on the same keyset as [server] (the PAM keyset, or the DataSync keyset when
     * [useDataSyncKeyset] is `true`) but holds no secretKey, so it can only authenticate via [PubNub.setToken]. Use
     * this for server-granted-token tests: PAM v3 tokens are keyset-scoped, so a token minted by [server] is only valid
     * for a client on that same keyset.
     */
    protected fun createAuthorizedClient(): PubNub = createPubNub {
        userId = UserId("authorized-client-${UUID.randomUUID()}")
        subscribeKey = serverSubKey()
        publishKey = serverPubKey()
        // no secretKey — the client authenticates only via setToken(...)
    }

    protected fun registerGuestClient(guestClient: PubNub) {
        mGuestClients.add(guestClient)
    }

    protected open fun getBasicPnConfiguration(): PNConfiguration.Builder {
        val clientConfig = PNConfiguration.builder(
            UserId("client-${UUID.randomUUID()}"),
            if (!needsServer()) {
                Keys.subKey
            } else {
                Keys.pamSubKey
            },
        )
        if (!needsServer()) {
            clientConfig.publishKey = Keys.pubKey
        } else {
            clientConfig.publishKey = Keys.pamPubKey
            clientConfig.authKey = provideAuthKey()!!
        }
        clientConfig.retryConfiguration = RetryConfiguration.None

        return clientConfig
    }

    private fun getServerPnConfiguration(action: PNConfiguration.Builder.() -> Unit = {}): PNConfiguration {
        serverConfig.subscribeKey = serverSubKey()
        serverConfig.publishKey = serverPubKey()
        serverConfig.secretKey = serverSecKey()
        serverConfig.httpLoggingInterceptor = HttpLoggingInterceptor()
        serverConfig.action()
        return serverConfig.build()
    }

    private fun destroyClient(client: PubNub) {
        client.unsubscribeAll()
        client.forceDestroy()
    }

    private fun needsServer() = provideAuthKey() != null

    private fun serverSubKey() = if (useDataSyncKeyset()) {
        Keys.pamSubKeyDS
    } else {
        Keys.pamSubKey
    }

    private fun serverPubKey() = if (useDataSyncKeyset()) {
        Keys.pamPubKeyDS
    } else {
        Keys.pamPubKey
    }

    private fun serverSecKey() = if (useDataSyncKeyset()) {
        Keys.pamSecKeyDS
    } else {
        Keys.pamSecKey
    }

    /**
     * `true` moves [server] and [createAuthorizedClient] to the dedicated DataSync keyset (`pamSubKeyDS` /
     * `pamPubKeyDS` / `pamSecKeyDS`). DataSync suites override this; every other suite stays on the PAM keyset.
     */
    protected open fun useDataSyncKeyset(): Boolean = false

    protected open fun onBefore() = noAction()

    protected open fun onAfter() = noAction()

    protected open fun onPrePubnub() = noAction()

    protected open fun provideAuthKey(): String? = null

    protected open fun provideStagingConfiguration(action: PNConfiguration.Builder.() -> Unit = {}): PNConfiguration? = null

    fun wait(seconds: Int = 3) {
        Thread.sleep((seconds * 1_000).toLong())
    }

    private fun noAction() {
        // No action
    }
}
