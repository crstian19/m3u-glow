package com.m3u.core.foundation.architecture.preferences

/**
 * Interface sizes offered in the appearance settings.
 *
 * [scale] multiplies the root density, so every dp and sp value grows or shrinks together.
 * The system display size and font size keep applying on top of it.
 *
 * The option is stored by [name], not by [scale], so the stored value stays stable if the
 * multiplier is tuned later.
 */
enum class UiScale(val scale: Float) {
    SMALL(0.85f),
    DEFAULT(1f),
    LARGE(1.15f),
    EXTRA_LARGE(1.3f);

    companion object {
        /** Resolves a stored option name, falling back to [DEFAULT] for unknown values. */
        fun fromStored(value: String?): UiScale =
            entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}
