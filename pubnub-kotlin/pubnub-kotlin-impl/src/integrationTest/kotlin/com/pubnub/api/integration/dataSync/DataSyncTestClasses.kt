package com.pubnub.api.integration.dataSync

import com.pubnub.test.CommonUtils

/**
 * Custom DataSync classes provisioned by `scripts/datasync/create-classes.sh`. The `Jvm` prefix marks them as this
 * repo's (Java + Kotlin) on the DataSync keyset shared with other SDKs. Keep in sync with `CLASS_PREFIX` in the script.
 */
object DataSyncTestClasses {
    /** Generic entity, used for both sides of every relationship. No custom props. */
    const val NODE = "JvmTestNode"

    /** Entity: `username` (full), `email` (simple, admin-only projection), `status`, `signupDate` (date). */
    const val USER = "JvmTestUser"

    /** SubKey subclass of the built-in `User` v1; adds `email` (simple). */
    const val SUB_USER = "JvmTestSubUser"

    /** SubKey subclass of the built-in `Channel` v1; adds `topic` (simple). */
    const val SUB_CHANNEL = "JvmTestSubChannel"

    /** MANY_TO_MANY relationship, [NODE] <-> [NODE]; `status` (full), `secret` (simple, admin-only projection). */
    const val FRIENDSHIP = "JvmTestFriendship"

    /** ONE_TO_ONE relationship, [NODE] <-> [NODE]; only exists to make DS-0801 reachable. */
    const val OWNERSHIP = "JvmTestOwnership"
}

/** Prefix of every instance id this repo creates on the shared DataSync keyset. */
const val DS_ID_PREFIX = "jvm-"

/**
 * A unique instance id `jvm-<kind>-<random>`. The `jvm-` prefix marks rows this repo creates on the DataSync keyset
 * shared with other SDKs; it is the only marker on built-in `User` / `Channel` / `Membership` rows.
 */
fun dsId(kind: String): String = "$DS_ID_PREFIX$kind-" + CommonUtils.randomValue()
