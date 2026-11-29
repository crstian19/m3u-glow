package com.m3u.data.repository.playlist

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.work.ExistingWorkPolicy
import com.m3u.data.database.model.DataSource
import com.m3u.data.database.model.Playlist
import com.m3u.data.database.model.PlaylistWithChannels
import com.m3u.data.database.model.Channel
import com.m3u.data.importing.ImportProgress
import com.m3u.data.parser.xtream.XtreamEpisodeInfo
import kotlinx.coroutines.flow.Flow
import java.util.UUID

interface PlaylistRepository {
    fun observeAll(): Flow<List<Playlist>>
    fun observeAllEpgs(): Flow<List<Playlist>>
    fun observePlaylistUrls(): Flow<List<String>>
    suspend fun get(url: String): Playlist?
    suspend fun getAll(): List<Playlist>
    suspend fun getAllAutoRefresh(): List<Playlist>
    suspend fun getBySource(source: DataSource): List<Playlist>
    suspend fun getCategoriesByPlaylistUrlIgnoreHidden(url: String, query: String): List<String>
    fun observeCategoriesByPlaylistUrlIgnoreHidden(url: String, query: String): Flow<List<String>>
    fun observe(url: String): Flow<Playlist?>
    fun observePlaylistWithChannels(url: String): Flow<PlaylistWithChannels?>
    suspend fun getPlaylistWithChannels(url: String): PlaylistWithChannels?

    /**
     * Imports an M3U playlist. [onProgress] receives every step of the import, from the
     * download, through reading and saving, to the final summary.
     */
    suspend fun m3uOrThrow(
        title: String,
        url: String,
        onProgress: (ImportProgress) -> Unit = {}
    )

    /**
     * Imports an Xtream account and returns the URLs of the playlists it saved. They use the
     * protocol and port the server reports, so they can differ from [basicUrl].
     */
    suspend fun xtreamOrThrow(
        title: String,
        basicUrl: String,
        username: String,
        password: String,
        type: String?,
        onProgress: (ImportProgress) -> Unit = {}
    ): List<String>

    suspend fun insertEpgAsPlaylist(title: String, epg: String)

    suspend fun refresh(
        url: String,
        reason: PlaylistRefreshReason = PlaylistRefreshReason.USER,
    )

    suspend fun refreshWithWorkId(
        url: String,
        reason: PlaylistRefreshReason = PlaylistRefreshReason.USER,
    ): UUID? {
        refresh(url, reason)
        return null
    }

    suspend fun unsubscribe(url: String): Playlist?

    suspend fun onUpdatePlaylistTitle(url: String, title: String)

    suspend fun backupOrThrow(uri: Uri)

    suspend fun restoreOrThrow(uri: Uri)

    suspend fun pinOrUnpinCategory(url: String, category: String)

    suspend fun hideOrUnhideCategory(url: String, category: String)

    suspend fun onUpdatePlaylistUserAgent(url: String, userAgent: String?)

    fun observeAllCounts(): Flow<Map<Playlist, Int>>

    suspend fun readEpisodesOrThrow(series: Channel): List<XtreamEpisodeInfo>

    suspend fun deleteEpgPlaylistAndProgrammes(epgUrl: String)

    suspend fun onUpdateEpgPlaylist(useCase: EpgPlaylistUseCase)
    suspend fun onUpdatePlaylistAutoRefreshProgrammes(playlistUrl: String)

    suspend fun onUpdatePlaylistAllowInsecureTls(playlistUrl: String, allowInsecureTls: Boolean)

    @Immutable
    sealed interface EpgPlaylistUseCase {
        data class Check(
            val playlistUrl: String,
            val epgUrl: String,
            val action: Boolean
        ): EpgPlaylistUseCase
        data class Upgrade(
            val playlistUrl: String,
            val epgUrl: String
        ): EpgPlaylistUseCase
    }
}

enum class PlaylistRefreshReason {
    USER,
    BACKGROUND,
}

/**
 * A refresh the user asked for restarts any running download of the same playlist.
 * A background refresh (for example the one fired when a playlist screen opens)
 * must not cancel a download that is already running, or opening the screen
 * repeatedly would restart it forever and the playlist would never finish loading.
 */
internal fun PlaylistRefreshReason.toWorkPolicy(): ExistingWorkPolicy = when (this) {
    PlaylistRefreshReason.USER -> ExistingWorkPolicy.REPLACE
    PlaylistRefreshReason.BACKGROUND -> ExistingWorkPolicy.KEEP
}
