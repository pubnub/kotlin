package com.pubnub.test.integration

import com.pubnub.api.PubNub
import com.pubnub.kmp.PLATFORM
import com.pubnub.test.BaseIntegrationTest

private var dataSyncSkipLogged = false

/**
 * `true` only on JS. JVM is covered by the `pubnub-kotlin-impl` DataSync integration suites (the KMP JVM layer
 * delegates to it). iOS can't run them: the tests sign requests with the secret key, and the Apple layer doesn't pass
 * a secret key to PubNubSwift (`PubNubImpl(configuration)` drops it); it is covered by its unit tests and the manual
 * iOS smoke checklist. Prints the skip reason once per process.
 */
internal fun dataSyncE2ERunnable(): Boolean {
    val runnable = PLATFORM == "JS"
    if (!runnable && !dataSyncSkipLogged) {
        dataSyncSkipLogged = true
        println("DataSync KMP integration tests skipped on $PLATFORM (they cover the JS implementation only)")
    }
    return runnable
}

/**
 * [pubnubDataSync] is the base class's `pubnubPamServer`: a client on the PAM keyset (`Keys.pamSubKey` /
 * `Keys.pamPubKey`, the same keyset the JVM DataSync integration tests use) that signs every request with
 * `Keys.pamSecKey`, so it needs no grants. The base class creates and destroys it. No `before`/`after` override here:
 * in `jsNodeTest` an overriding `before()` was not run, leaving a `lateinit` client uninitialized.
 */
abstract class BaseDataSyncIntegrationTest : BaseIntegrationTest() {
    val pubnubDataSync: PubNub get() = pubnubPamServer
}
