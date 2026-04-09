package com.youtubedown.alootcold.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.youtubedown.alootcold.model.DownloadTask
import com.youtubedown.alootcold.model.DownloadStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadTaskDao {

    @Query("SELECT * FROM download_tasks ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<DownloadTask>>

    @Query("SELECT * FROM download_tasks WHERE status IN (:statuses) ORDER BY createdAt DESC")
    fun getActiveTasks(statuses: List<DownloadStatus> = listOf(
        DownloadStatus.PENDING,
        DownloadStatus.DOWNLOADING,
        DownloadStatus.PAUSED
    )): Flow<List<DownloadTask>>

    @Query("SELECT * FROM download_tasks WHERE id = :id")
    fun getTaskById(id: Long): Flow<DownloadTask?>

    @Insert
    suspend fun insertTask(task: DownloadTask): Long

    @androidx.room.Update
    suspend fun updateTask(task: DownloadTask)

    @Query("DELETE FROM download_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("DELETE FROM download_tasks WHERE status = 'COMPLETED'")
    suspend fun deleteCompletedTasks(): Int

    @Query("DELETE FROM download_tasks")
    suspend fun clearAll()
}
