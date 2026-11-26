package com.m3u.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.m3u.data.database.model.ChannelMediaInfo
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelMediaInfoDao {
    @Upsert
    suspend fun upsert(info: ChannelMediaInfo)

    @Query("SELECT * FROM channel_media_info WHERE playlist_url = :playlistUrl AND channel_url = :channelUrl")
    suspend fun get(playlistUrl: String, channelUrl: String): ChannelMediaInfo?

    @Query("SELECT * FROM channel_media_info")
    fun observeAll(): Flow<List<ChannelMediaInfo>>
}
