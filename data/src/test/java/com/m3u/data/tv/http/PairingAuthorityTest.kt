package com.m3u.data.tv.http

import java.security.SecureRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PairingAuthorityTest {
    private val authority = PairingAuthority(SecureRandom())

    private fun wrongPin(): String = if (authority.pin.value == 123_456) "654321" else "123456"

    @Test
    fun rightPinReturnsATokenThatAuthorizes() {
        val token = authority.pair(authority.pin.value.toString())
        assertNotNull(token)
        assertTrue(authority.isAuthorized(token))
    }

    @Test
    fun wrongOrMissingPinReturnsNoToken() {
        assertNull(authority.pair(wrongPin()))
        assertNull(authority.pair(null))
        assertNull(authority.pair(""))
    }

    @Test
    fun unknownTokensAreRejected() {
        assertFalse(authority.isAuthorized(null))
        assertFalse(authority.isAuthorized(""))
        assertFalse(authority.isAuthorized("not-a-token"))
    }

    @Test
    fun pinIsSingleUse() {
        val pin = authority.pin.value.toString()
        assertNotNull(authority.pair(pin))
        assertNotEquals(pin, authority.pin.value.toString())
        assertNull(authority.pair(pin))
    }

    @Test
    fun pinRotatesAfterTooManyWrongGuesses() {
        val pin = authority.pin.value
        repeat(PairingAuthority.MAX_FAILURES - 1) { assertNull(authority.pair(wrongPin())) }
        assertEquals(pin, authority.pin.value, "pin must survive a few typos")
        assertNull(authority.pair(wrongPin()))
        assertNotEquals(pin, authority.pin.value, "pin must change after ${PairingAuthority.MAX_FAILURES} failures")
        assertNull(authority.pair(pin.toString()), "the old pin must no longer pair")
    }

    @Test
    fun pinsAreSixDigits() {
        repeat(1_000) {
            authority.rotatePin()
            assertEquals(6, authority.pin.value.toString().length)
        }
    }

    @Test
    fun tokensAreUniqueAndOldestIsDroppedPastTheLimit() {
        val tokens = List(PairingAuthority.MAX_TOKENS + 1) {
            assertNotNull(authority.pair(authority.pin.value.toString()))
        }
        assertEquals(tokens.size, tokens.toSet().size)
        assertFalse(authority.isAuthorized(tokens.first()))
        tokens.drop(1).forEach { assertTrue(authority.isAuthorized(it)) }
    }
}
