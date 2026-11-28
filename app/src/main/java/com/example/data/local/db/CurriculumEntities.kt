package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey val lessonId: String,
    val bookId: String,
    val gradeNumber: Int,
    val currentPageIndex: Int,
    val totalPages: Int,
    val isCompleted: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "offline_packages")
data class OfflinePackageEntity(
    @PrimaryKey val bookId: String,
    val gradeNumber: Int,
    val packageVersion: String,
    val statusName: String,
    val localDirectoryPath: String?,
    val bytesStored: Long,
    val updatedAtMillis: Long
)
