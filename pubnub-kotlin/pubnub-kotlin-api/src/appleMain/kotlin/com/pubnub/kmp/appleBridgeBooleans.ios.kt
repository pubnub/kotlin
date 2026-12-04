package com.pubnub.kmp

import cocoapods.PubNubSwift.KMPAnyJSON
import kotlinx.cinterop.ExperimentalForeignApi

/*
 * Kotlin → Swift values outside DataSync (`message`, `meta`, `state`, `custom`).
 *
 * From PubNubSwift 11.2.1 an NSNumber is a JSON boolean only when it is the kCFBooleanTrue/False singleton. The
 * Kotlin/Native runtime currently bridges a Kotlin `Boolean` to that singleton (see `kotlinBooleanBridgingIsReported`),
 * but that is a runtime detail, not a contract: every hand-off swaps Kotlin booleans for the singletons explicitly so
 * the JSON type never depends on it.
 */

/**
 * Returns [value] with every Kotlin `Boolean` replaced by the matching CFBoolean singleton.
 *
 * Walks `Map` (→ `LinkedHashMap`, keys and `null` values kept) and `List` (→ `ArrayList`, `null` elements kept)
 * only; any other value, including arrays and custom objects, is returned as the same instance.
 */
internal fun appleBridgeBooleans(value: Any?): Any? =
    when (value) {
        is Boolean -> cfBoolean(value)
        is Map<*, *> -> LinkedHashMap<Any?, Any?>(value.size).apply {
            for ((key, item) in value) {
                put(key, appleBridgeBooleans(item))
            }
        }
        is List<*> -> value.mapTo(ArrayList(value.size)) { appleBridgeBooleans(it) }
        else -> value
    }

/** `message` / `meta` for publish, send-file and publish-file-message, ready for Swift. */
internal data class AppleMessageArgs<out M>(val message: M, val meta: Any?)

/**
 * [M] keeps the caller's nullability (`Any` for publish, whose Swift `message` is `_Nonnull`; `Any?` for files):
 * [appleBridgeBooleans] never turns a non-null value into `null`, so the erased cast is safe.
 */
@Suppress("UNCHECKED_CAST")
internal fun <M> publishArgs(message: M, meta: Any?): AppleMessageArgs<M> =
    AppleMessageArgs(appleBridgeBooleans(message) as M, appleBridgeBooleans(meta))

/** Signal `message` (no `meta`), ready for Swift. */
internal fun messageArg(message: Any): Any = publishArgs(message, null).message

/** App Context `custom` as Swift `KMPAnyJSON`. */
@OptIn(ExperimentalForeignApi::class)
internal fun customArg(custom: Any?): KMPAnyJSON = KMPAnyJSON(appleBridgeBooleans(custom))

/** Presence `state` as Swift `KMPAnyJSON`. */
@OptIn(ExperimentalForeignApi::class)
internal fun stateArg(state: Any?): KMPAnyJSON = KMPAnyJSON(appleBridgeBooleans(state))
