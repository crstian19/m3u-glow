package com.m3u.data.importing

import androidx.compose.runtime.Immutable
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

/** The step an import is in. The order is the order an import reports them. */
enum class ImportStep {
    DOWNLOADING,
    READING,
    SAVING,
    PROGRAMME_GUIDE,
    DONE,
    FAILED,
}

/**
 * A failure an import can report to the user.
 *
 * None of the values carry the playlist URL, a server address or credentials: the text shown
 * to the user comes from string resources that only use the reason itself.
 */
sealed interface ImportFailure {
    data object NoConnection : ImportFailure
    data class HttpStatus(val code: Int) : ImportFailure
    data object Tls : ImportFailure
    data object InvalidFormat : ImportFailure
    data object Cancelled : ImportFailure
    data object Unknown : ImportFailure

    /** Whether running the same import again can plausibly succeed. */
    val isRetryable: Boolean
        get() = when (this) {
            NoConnection, Unknown -> true
            is HttpStatus -> code == 408 || code == 429 || code >= 500
            Tls, InvalidFormat, Cancelled -> false
        }
}

/**
 * What a playlist import is doing right now.
 *
 * [current] and [total] are channel, programme or byte counts depending on [step]:
 * - [ImportStep.DOWNLOADING]: [bytesRead] and [bytesTotal]
 * - [ImportStep.READING]: [current] channels found, no total
 * - [ImportStep.SAVING]: [current] of [total] channels saved
 * - [ImportStep.PROGRAMME_GUIDE]: [current] programmes loaded
 * - [ImportStep.DONE]: [current] channels, [groups] groups and [elapsedMillis]
 * - [ImportStep.FAILED]: [failure]
 */
@Immutable
data class ImportProgress(
    val step: ImportStep,
    val current: Long = 0L,
    val total: Long? = null,
    val bytesRead: Long = 0L,
    val bytesTotal: Long? = null,
    val groups: Long? = null,
    val elapsedMillis: Long? = null,
    val failure: ImportFailure? = null,
    /** Marks the last state of an import whose step alone does not end the notification. */
    val terminal: Boolean = false,
) {
    /** The determinate fraction for steps whose total is known, else null. */
    val fraction: Float?
        get() {
            val value = when (step) {
                ImportStep.DOWNLOADING -> {
                    val total = bytesTotal?.takeIf { it > 0L } ?: return null
                    bytesRead.toFloat() / total.toFloat()
                }
                ImportStep.SAVING -> {
                    val total = total?.takeIf { it > 0L } ?: return null
                    current.toFloat() / total.toFloat()
                }
                else -> return null
            }
            return value.coerceIn(0f, 1f)
        }

    val isFinal: Boolean
        get() = terminal || step == ImportStep.DONE || step == ImportStep.FAILED
}

/** The server answered with a status the import cannot use. */
class HttpStatusException(val code: Int) : IOException("HTTP $code")

/** The source did not contain a playlist the parser understands. */
class InvalidPlaylistFormatException : IOException("Invalid playlist format")

/**
 * Maps a thrown failure to the reason shown to the user.
 *
 * Exception messages may contain the playlist URL, including its credentials, so they are
 * never used as the user-visible reason.
 */
fun importFailureOf(error: Throwable): ImportFailure {
    var current: Throwable? = error
    var depth = 0
    while (current != null && depth < MAX_CAUSE_DEPTH) {
        val failure = when (current) {
            is HttpStatusException -> ImportFailure.HttpStatus(current.code)
            is HttpException -> ImportFailure.HttpStatus(current.code())
            is SSLException,
            is CertificateException,
            is CertPathValidatorException -> ImportFailure.Tls
            is UnknownHostException,
            is ConnectException,
            is SocketTimeoutException,
            is NoRouteToHostException,
            is SocketException -> ImportFailure.NoConnection
            is InvalidPlaylistFormatException -> ImportFailure.InvalidFormat
            is CancellationException -> ImportFailure.Cancelled
            else -> null
        }
        if (failure != null) return failure
        current = current.cause
        depth++
    }
    return ImportFailure.Unknown
}

private const val MAX_CAUSE_DEPTH = 8
