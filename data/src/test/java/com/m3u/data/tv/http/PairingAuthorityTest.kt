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
    private var now = 1_000_000L
    private val authority = PairingAuthority(SecureRandom()) { now }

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
        now += PairingAuthority.MAX_LOCKOUT_MILLIS
        assertNull(authority.pair(pin.toString()), "the old pin must no longer pair")
    }

    /**
     * Rotating the pin alone did not slow a guesser down: every guess still had the same odds,
     * so a LAN device sending guesses as fast as the TV answered found a pin within minutes.
     */
    @Test
    fun tooManyWrongGuessesRefuseEveryAttemptForAWhile() {
        repeat(PairingAuthority.MAX_FAILURES) { authority.pair(wrongPin()) }
        val pin = authority.pin.value.toString()

        now += PairingAuthority.BASE_LOCKOUT_MILLIS - 1
        assertNull(authority.pair(pin), "even the right pin must wait out the pause")
        assertEquals(pin, authority.pin.value.toString(), "attempts during the pause do not count")

        now += 1
        assertNotNull(authority.pair(pin))
    }

    private fun lockOut() = repeat(PairingAuthority.MAX_FAILURES) { authority.pair(wrongPin()) }

    /** Checks that the right pin is refused until [pause] has passed, then pairs. */
    private fun assertPause(pause: Long) {
        val pin = authority.pin.value.toString()
        val start = now
        now = start + pause - 1
        assertNull(authority.pair(pin), "still locked just before $pause ms")
        now = start + pause
        assertNotNull(authority.pair(pin), "unlocked after $pause ms")
    }

    @Test
    fun eachLockoutDoublesThePauseAndPairingResetsIt() {
        val base = PairingAuthority.BASE_LOCKOUT_MILLIS
        lockOut()
        now += base
        lockOut()
        assertPause(2 * base)

        lockOut()
        assertPause(base)
    }

    @Test
    fun thePauseNeverGrowsPastTheLimit() {
        repeat(40) {
            lockOut()
            now += PairingAuthority.MAX_LOCKOUT_MILLIS
        }
        lockOut()
        assertPause(PairingAuthority.MAX_LOCKOUT_MILLIS)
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
