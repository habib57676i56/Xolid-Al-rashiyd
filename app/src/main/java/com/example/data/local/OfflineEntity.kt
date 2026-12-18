package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "offline_lectures")
data class OfflineLectureEntity(
    @PrimaryKey val lectureId: String,
    val scholarId: String,
    val scholarName: String,
    val title: String,
    val arabicTitle: String,
    val mediaType: String,
    val localFilePath: String?,
    val transcriptAr: String?,
    val transcriptEn: String?,
    val downloadedAtMillis: Long
)
