package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineDao {
    @Query("SELECT * FROM offline_lectures ORDER BY downloadedAtMillis DESC")
    fun observeAll(): Flow<List<OfflineLectureEntity>>

    @Query("SELECT * FROM offline_lectures WHERE lectureId = :id LIMIT 1")
    suspend fun getById(id: String): OfflineLectureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OfflineLectureEntity)

    @Query("DELETE FROM offline_lectures WHERE lectureId = :id")
    suspend fun deleteById(id: String)
}
