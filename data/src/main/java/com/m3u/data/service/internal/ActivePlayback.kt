package com.m3u.data.service.internal

import com.m3u.data.database.model.Channel
import com.m3u.data.database.model.Playlist

/**
 * The channel and playlist a playback generation is playing, recorded when it starts.
 *
 * The player's public `channel` and `playlist` flows follow the media command on another
 * dispatcher, so right after a zap they can still hold the previous channel, or nothing.
 * Settings that decide how a stream is opened (certificate checks) and what is stored about
 * it (the codec badge) must come from here instead.
 */
internal class ActivePlayback {
    data class Target(val generation: Long, val channel: Channel, val playlist: Playlist?)

    @Volatile
    private var target: Target? = null

    fun start(generation: Long, channel: Channel, playlist: Playlist?) {
        target = Target(generation, channel, playlist)
    }

    fun clear() {
        target = null
    }

    /** The target of [generation], or null once a newer playback has started. */
    fun of(generation: Long): Target? = target?.takeIf { it.generation == generation }
}
