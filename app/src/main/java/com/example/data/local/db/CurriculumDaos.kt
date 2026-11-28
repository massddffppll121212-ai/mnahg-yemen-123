package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingProgressDao {
    @Query("SELECT * FROM reading_progress WHERE gradeNumber = :gradeNumber")
    fun observeProgressForGrade(gradeNumber: Int): Flow<List<ReadingProgressEntity>>

    @Query("SELECT * FROM reading_progress WHERE bookId = :bookId")
    fun observeProgressForBook(bookId: String): Flow<List<ReadingProgressEntity>>

    @Query("SELECT * FROM reading_progress WHERE lessonId = :lessonId LIMIT 1")
    fun observeProgressForLesson(lessonId: String): Flow<ReadingProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ReadingProgressEntity)
}

@Dao
interface OfflinePackageDao {
    @Query("SELECT * FROM offline_packages WHERE gradeNumber = :gradeNumber")
    fun observePackagesForGrade(gradeNumber: Int): Flow<List<OfflinePackageEntity>>

    @Query("SELECT * FROM offline_packages WHERE bookId = :bookId LIMIT 1")
    fun observePackageForBook(bookId: String): Flow<OfflinePackageEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackage(pkg: OfflinePackageEntity)
}
