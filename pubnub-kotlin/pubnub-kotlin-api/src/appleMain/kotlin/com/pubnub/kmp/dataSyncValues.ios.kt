package com.pubnub.kmp

import cocoapods.PubNubSwift.KMPAnyJSON
import cocoapods.PubNubSwift.KMPDataSyncAddOperation
import cocoapods.PubNubSwift.KMPDataSyncCopyOperation
import cocoapods.PubNubSwift.KMPDataSyncMoveOperation
import cocoapods.PubNubSwift.KMPDataSyncPatchOperation
import cocoapods.PubNubSwift.KMPDataSyncRemoveOperation
import cocoapods.PubNubSwift.KMPDataSyncReplaceOperation
import cocoapods.PubNubSwift.KMPDataSyncTestOperation
import com.pubnub.api.datasync.DataSyncJsonValues
import com.pubnub.api.models.consumer.datasync.entity.PNJsonPatchOperation
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.interpretObjCPointer
import kotlinx.cinterop.toKString
import platform.CoreFoundation.kCFBooleanFalse
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.NSArray
import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSDictionary
import platform.Foundation.NSMutableArray
import platform.Foundation.NSMutableDictionary
import platform.Foundation.NSNull
import platform.Foundation.NSNumber
import platform.Foundation.allKeys
import platform.Foundation.setValue

/*
 * DataSync value conversion between Kotlin and PubNubSwift (`Any?` parameters and `KMPAnyJSON` results).
 *
 * PubNubSwift turns every `Any` into JSON through `AnyJSONType(rawValue:)`. Up to 11.2.0 that switch tests `as Bool`
 * before `as Int`, and Foundation bridges any NSNumber equal to 0 or 1 to `Bool`, so a 0/1 number goes out as JSON
 * `false`/`true` (fixed in 11.2.1: NSNumber is a boolean only when it is the kCFBooleanTrue/False singleton).
 * Booleans are converted to that singleton explicitly rather than relying on how Kotlin/Native bridges `Boolean`.
 */

@OptIn(ExperimentalForeignApi::class)
private val cfBooleanTrue: NSNumber = interpretObjCPointer(requireNotNull(kCFBooleanTrue).rawValue)

@OptIn(ExperimentalForeignApi::class)
private val cfBooleanFalse: NSNumber = interpretObjCPointer(requireNotNull(kCFBooleanFalse).rawValue)

/** The `kCFBooleanTrue` / `kCFBooleanFalse` singleton for [value]: the only NSNumbers Swift treats as JSON booleans. */
internal fun cfBoolean(value: Boolean): NSNumber =
    if (value) {
        cfBooleanTrue
    } else {
        cfBooleanFalse
    }

/** `true` if [number] is one of the CFBoolean singletons (identity, like Swift's `=== kCFBooleanTrue`). */
internal fun isCFBoolean(number: NSNumber): Boolean = number === cfBooleanTrue || number === cfBooleanFalse

/**
 * Behavioral probe: does the linked PubNubSwift turn a non-boolean NSNumber equal to 1 into a JSON boolean?
 *
 * It sends `{"p": 1}` (objCType `q`) through `KMPAnyJSON`, which uses the same `AnyJSON(value)` →
 * `AnyJSONType(rawValue:)` path as the DataSync write calls, and checks whether a CFBoolean comes back. Anything
 * unexpected counts as "coerces" (fail-safe). Evaluated once per process.
 */
internal object AppleJsonNumberFidelity {
    @OptIn(ExperimentalForeignApi::class)
    val swiftCoercesZeroOneToBool: Boolean by lazy {
        try {
            val echoed = KMPAnyJSON(mapOf("p" to NSNumber(longLong = 1L))).asMap()?.get("p")
            echoed !is NSNumber || isCFBoolean(echoed)
        } catch (e: Throwable) {
            true
        }
    }
}

/**
 * Converts a [DataSyncJsonValues.normalize]d tree into the Foundation values handed to Swift.
 *
 * Booleans become CFBoolean singletons, integers `NSNumber(longLong:)` (objCType `q`), floating point
 * `NSNumber(double:)` (objCType `d`), maps `NSMutableDictionary`, lists `NSMutableArray` (null element → `NSNull`).
 * While [coercesZeroOne] (the linked pod has the 0/1 → Bool bug), a non-boolean number equal to 0 or 1 is rejected
 * with [IllegalArgumentException] instead of being silently sent as a JSON boolean.
 */
internal fun toAppleJson(
    op: String,
    normalized: Any?,
    path: String,
    coercesZeroOne: Boolean = AppleJsonNumberFidelity.swiftCoercesZeroOneToBool,
): Any? =
    when (normalized) {
        null -> null
        is String -> normalized
        is Boolean -> cfBoolean(normalized)
        is Byte, is Short, is Int, is Long -> {
            val v = (normalized as Number).toLong()
            if (coercesZeroOne && (v == 0L || v == 1L)) {
                throw zeroOneRejected(op, normalized, v == 1L, path)
            }
            NSNumber(longLong = v)
        }
        is Float, is Double -> {
            val v = (normalized as Number).toDouble()
            if (coercesZeroOne && (v == 0.0 || v == 1.0)) {
                throw zeroOneRejected(op, normalized, v == 1.0, path)
            }
            NSNumber(double = v)
        }
        is Map<*, *> -> {
            val dictionary = NSMutableDictionary()
            for ((key, item) in normalized) {
                val name = key.toString()
                dictionary.setValue(toAppleJson(op, item, "$path/$name", coercesZeroOne) ?: NSNull.`null`(), forKey = name)
            }
            dictionary
        }
        is List<*> -> {
            val array = NSMutableArray()
            normalized.forEachIndexed { index, item ->
                array.addObject(toAppleJson(op, item, "$path[$index]", coercesZeroOne) ?: NSNull.`null`())
            }
            array
        }
        else -> error("DataSync $op: unexpected normalized value of type ${normalized::class.simpleName} at $path")
    }

private fun zeroOneRejected(op: String, value: Any, asTrue: Boolean, path: String): IllegalArgumentException {
    val json = asTrue.toString()
    return IllegalArgumentException(
        "DataSync $op: number $value at $path would be sent as JSON $json by the " +
            "linked PubNubSwift (Bool coercion in AnyJSONType, fixed in PubNubSwift 11.2.1)"
    )
}

/** The production write entry for a DataSync `payload` or patch `value`: normalize, then [toAppleJson]. */
internal fun appleDataSyncWriteValue(op: String, value: Any?, path: String): Any? =
    toAppleJson(op, DataSyncJsonValues.normalize(op, value, "Apple", path), path)

/**
 * Builds the typed Swift patch operations, in order. A `null` value is passed as Swift `nil` (Swift sends
 * `"value": null`). An unknown `op` has no Swift class, so it fails before I/O with [IllegalArgumentException].
 * A missing `from` on move/copy is sent as `""` and left to the server, like JVM.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun appleDataSyncPatchOps(op: String, operations: List<PNJsonPatchOperation>): List<KMPDataSyncPatchOperation> =
    operations.map {
        when (it.op) {
            "add" -> KMPDataSyncAddOperation(path = it.path, value = patchValue(op, it.value))
            "remove" -> KMPDataSyncRemoveOperation(path = it.path)
            "replace" -> KMPDataSyncReplaceOperation(path = it.path, value = patchValue(op, it.value))
            "move" -> KMPDataSyncMoveOperation(from = it.from.orEmpty(), path = it.path)
            "copy" -> KMPDataSyncCopyOperation(from = it.from.orEmpty(), path = it.path)
            "test" -> KMPDataSyncTestOperation(path = it.path, value = patchValue(op, it.value))
            else -> throw IllegalArgumentException("DataSync $op: unknown op '${it.op}'")
        }
    }

private fun patchValue(op: String, value: Any?): Any? = value?.let { appleDataSyncWriteValue(op, it, "value") }

/**
 * Converts a value read from Swift (`KMPAnyJSON.asMap()` content) into plain Kotlin JSON values.
 *
 * `NSNull` → `null` (the key is kept); maps → `LinkedHashMap<String, Any?>`; lists → `ArrayList`; an NSNumber →
 * `Boolean` if it is a CFBoolean, `Long` for signed integer objCTypes, `Long` for unsigned ones up to `Long.MAX_VALUE`
 * and a positive `Double` above it (never a wrapped negative), `Double` otherwise (including `NSDecimalNumber`).
 */
@OptIn(ExperimentalForeignApi::class)
internal fun fromAppleJson(value: Any?): Any? =
    when (value) {
        null, is NSNull -> null
        is NSNumber -> fromAppleNumber(value)
        is String, is Boolean, is Number -> value
        is Map<*, *> -> LinkedHashMap<String, Any?>(value.size).apply {
            for ((key, item) in value) {
                put(key.toString(), fromAppleJson(item))
            }
        }
        is List<*> -> value.mapTo(ArrayList(value.size)) { fromAppleJson(it) }
        is NSDictionary -> LinkedHashMap<String, Any?>().apply {
            for (key in value.allKeys) {
                put(key.toString(), fromAppleJson(value.objectForKey(key)))
            }
        }
        is NSArray -> ArrayList<Any?>().apply {
            for (index in 0uL until value.count) {
                add(fromAppleJson(value.objectAtIndex(index)))
            }
        }
        else -> value
    }

private const val SIGNED_INTEGER_TYPES = "csilq"
private const val UNSIGNED_INTEGER_TYPES = "CSILQ"

@OptIn(ExperimentalForeignApi::class)
private fun fromAppleNumber(number: NSNumber): Any {
    if (isCFBoolean(number)) {
        return number.boolValue
    }
    if (number is NSDecimalNumber) {
        return number.doubleValue
    }
    val type = number.objCType?.toKString().orEmpty()
    return when {
        type.length == 1 && type[0] in SIGNED_INTEGER_TYPES -> number.longLongValue
        type.length == 1 && type[0] in UNSIGNED_INTEGER_TYPES -> {
            val unsigned = number.unsignedLongLongValue
            if (unsigned <= Long.MAX_VALUE.toULong()) {
                unsigned.toLong()
            } else {
                number.doubleValue
            }
        }
        else -> number.doubleValue
    }
}
