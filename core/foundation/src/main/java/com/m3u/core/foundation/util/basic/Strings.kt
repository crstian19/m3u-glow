@file:Suppress("unused")
package com.m3u.core.foundation.util.basic

import java.util.Locale

fun String.title(): String {
    if (this.isEmpty()) return this
    val split = this.split(" ")
    return split.joinToString(
        separator = " ",
        transform = { word -> word.replaceFirstChar { it.titlecase(Locale.getDefault()) } }
    )
}

/**
 * Capitalises the first letter of every sentence (start, and after `.`, `!` or `?` followed by
 * whitespace) and leaves everything else untouched, so `URLs`, `HTTPS` and `playlist.m3u` keep
 * their shape. Material 3 uses sentence case for supporting text.
 */
fun String.sentenceCase(): String {
    if (this.isEmpty()) return this
    val builder = StringBuilder(length)
    var sentenceStart = true
    for ((index, character) in this.withIndex()) {
        val endsSentence = (character == '.' || character == '!' || character == '?') &&
            index + 1 < length && this[index + 1].isWhitespace()
        when {
            endsSentence -> {
                builder.append(character)
                sentenceStart = true
            }

            character.isLetter() -> {
                builder.append(
                    if (sentenceStart) character.titlecase(Locale.getDefault())
                    else character.toString()
                )
                sentenceStart = false
            }

            else -> {
                builder.append(character)
                if (character.isLetterOrDigit()) sentenceStart = false
            }
        }
    }
    return builder.toString()
}

fun String.startsWithAny(vararg prefix: String, ignoreCase: Boolean = false): Boolean {
    return prefix.any { startsWith(it, ignoreCase) }
}

fun String.startWithHttpScheme(): Boolean = startsWithAny(
    "http://", "https://",
    ignoreCase = true
)