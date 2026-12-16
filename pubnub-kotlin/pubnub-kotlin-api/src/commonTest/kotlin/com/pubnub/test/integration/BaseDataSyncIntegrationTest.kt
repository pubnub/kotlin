package com.pubnub.test.integration

import com.pubnub.api.PubNub
import com.pubnub.kmp.PLATFORM
import com.pubnub.test.BaseIntegrationTest
import com.pubnub.test.randomString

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
 * [pubnubDataSync] is the base class's `pubnubDataSyncServer`: a client on the dedicated DataSync keyset
 * (`Keys.pamSubKeyDS` / `Keys.pamPubKeyDS`, the same keyset the JVM DataSync integration tests use; CI provides it via
 * the `SDK_DS_*` secrets) that signs every request with `Keys.pamSecKeyDS`, so it needs no grants. The base class
 * creates and destroys it. No `before`/`after` override here: in `jsNodeTest` an overriding `before()` was not run,
 * leaving a `lateinit` client uninitialized.
 *
 * The keyset is might be shared with other SDKs, so every class this suite uses comes from [DataSyncTestClasses] (`Jvm` prefix)
 * and every instance id from [dsId] (`jvm-` prefix).
 */
abstract class BaseDataSyncIntegrationTest : BaseIntegrationTest() {
    val pubnubDataSync: PubNub get() = pubnubDataSyncServer
}

/**
 * Custom DataSync classes provisioned by `scripts/datasync/create-classes.sh`. The `Jvm` prefix marks them as this
 * repo's (Java + Kotlin, including this JS KMP suite) on the DataSync keyset shared with other SDKs. Keep in sync
 * with `CLASS_PREFIX` in the script.
 */
internal object DataSyncTestClasses {
    const val NODE = "JvmTestNode"
    const val USER = "JvmTestUser"
    const val SUB_USER = "JvmTestSubUser"
    const val SUB_CHANNEL = "JvmTestSubChannel"
    const val FRIENDSHIP = "JvmTestFriendship"
    const val OWNERSHIP = "JvmTestOwnership"
}

/**
 * A unique instance id `jvm-<kind>-<random>`. The `jvm-` prefix marks rows this repo creates on the DataSync keyset
 * shared with other SDKs; it is the only marker on built-in `User` / `Channel` / `Membership` rows.
 */
internal fun dsId(kind: String): String = "jvm-$kind-${randomString()}${randomString()}"
