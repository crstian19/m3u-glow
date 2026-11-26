package com.m3u.data.tv.http

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pairs phones with this TV. The TV shows [pin] on screen; a phone that sends the right pin
 * gets a random bearer token that every other endpoint requires.
 *
 * The pin is never broadcast on the network. After [MAX_FAILURES] wrong guesses it is replaced,
 * so a device on the LAN cannot try all one million codes.
 */
@Singleton
class PairingAuthority internal constructor(private val random: SecureRandom) {
    @Inject
    constructor() : this(SecureRandom())

    private val _pin = MutableStateFlow(newPin())
    val pin: StateFlow<Int> = _pin.asStateFlow()

    private val tokens = LinkedHashSet<String>()
    private var failures = 0

    /** Returns a new token if [candidate] matches the pin on screen, or null. */
    @Synchronized
    fun pair(candidate: String?): String? {
        if (candidate == null || !constantTimeEquals(candidate, _pin.value.toString())) {
            failures++
            if (failures >= MAX_FAILURES) rotatePin()
            return null
        }
        val token = newToken()
        tokens += token
        while (tokens.size > MAX_TOKENS) tokens.remove(tokens.first())
        // A pin is single use: the next phone has to read the new one from the screen.
        rotatePin()
        return token
    }

    @Synchronized
    fun isAuthorized(token: String?): Boolean =
        token != null && tokens.any { constantTimeEquals(it, token) }

    @Synchronized
    fun rotatePin() {
        failures = 0
        _pin.value = newPin()
    }

    private fun newPin(): Int = PIN_MIN + random.nextInt(PIN_MAX - PIN_MIN + 1)

    private fun newToken(): String {
        val bytes = ByteArray(TOKEN_BYTES).also(random::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(), b.toByteArray())

    internal companion object {
        const val PIN_MIN = 100_000
        const val PIN_MAX = 999_999
        const val MAX_FAILURES = 5
        const val MAX_TOKENS = 8
        const val TOKEN_BYTES = 32
    }
}
