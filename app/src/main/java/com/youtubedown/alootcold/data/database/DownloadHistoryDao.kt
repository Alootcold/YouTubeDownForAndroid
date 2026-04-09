package com.youtubedown.alootcold.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.youtubedown.alootcold.model.DownloadHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadHistoryDao {

    @Query("SELECT * FROM download_history ORDER BY completedAt DESC")
    fun getAllHistory(): Flow<List<DownloadHistory>>

    @Query("SELECT * FROM download_history WHERE id = :id")
    fun getHistoryById(id: Long): Flow<DownloadHistory?>

    @Insert
    suspend fun insertHistory(history: DownloadHistory): Long

    @Query("DELETE FROM download_history WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM download_history")
    suspend fun deleteAllHistory(): Int
}
