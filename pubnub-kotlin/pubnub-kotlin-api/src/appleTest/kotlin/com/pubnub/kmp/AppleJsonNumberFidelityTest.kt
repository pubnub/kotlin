package com.pubnub.kmp

import kotlin.test.Test

/**
 * Reports what the linked PubNubSwift does with a 0/1 NSNumber. Print only: the fix (PubNubSwift 11.2.1) is not on
 * trunk yet, so either answer is valid here. Once it is, assert `false`.
 */
class AppleJsonNumberFidelityTest {
    @Test
    fun reportLinkedPodBehavior() {
        println("AppleJsonNumberFidelity.swiftCoercesZeroOneToBool = ${AppleJsonNumberFidelity.swiftCoercesZeroOneToBool}")
    }
}
