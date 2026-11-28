package com.example.data.curriculum

import com.example.data.local.db.OfflinePackageDao
import com.example.data.local.db.OfflinePackageEntity
import com.example.data.local.db.ReadingProgressDao
import com.example.data.local.db.ReadingProgressEntity
import com.example.data.model.CurriculumCatalog
import com.example.data.model.CurriculumLesson
import com.example.data.model.GradeCurriculum
import com.example.data.model.OfflinePackageStatus
import com.example.data.model.SubjectBook
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface CurriculumRepository {
    suspend fun getCatalog(): Result<CurriculumCatalog>
    suspend fun getGradeCurriculum(gradeNumber: Int): Result<GradeCurriculum>
    suspend fun getBookByStableId(bookId: String): Result<SubjectBook>
    suspend fun getLessonByStableId(lessonId: String): Result<CurriculumLesson>

    fun observeProgressForGrade(gradeNumber: Int): Flow<Map<String, ReadingProgressEntity>>
    fun observeProgressForBook(bookId: String): Flow<Map<String, ReadingProgressEntity>>
    fun observeProgressForLesson(lessonId: String): Flow<ReadingProgressEntity?>

    suspend fun saveLessonProgress(
        lesson: CurriculumLesson,
        currentPageIndex: Int,
        markCompleted: Boolean = false
    )

    fun observeOfflinePackageForBook(bookId: String): Flow<OfflinePackageStatus>
    suspend fun ensureBookOfflineManifestRecorded(book: SubjectBook, catalogVersion: String)
}

class DefaultCurriculumRepository(
    private val dataSource: CurriculumDataSource,
    private val readingProgressDao: ReadingProgressDao,
    private val offlinePackageDao: OfflinePackageDao
) : CurriculumRepository {

    private val cacheMutex = Mutex()
    private var cachedCatalog: CurriculumCatalog? = null

    override suspend fun getCatalog(): Result<CurriculumCatalog> {
        cachedCatalog?.let { return Result.success(it) }
        return cacheMutex.withLock {
            cachedCatalog?.let { return@withLock Result.success(it) }
            runCatching {
                dataSource.loadCatalog().also { cachedCatalog = it }
            }
        }
    }

    override suspend fun getGradeCurriculum(gradeNumber: Int): Result<GradeCurriculum> {
        return getCatalog().mapCatching { catalog ->
            catalog.grades.firstOrNull { it.gradeNumber == gradeNumber }
                ?: error("الصف الدراسي غير متوفر في الفهرس الحالي: $gradeNumber")
        }
    }

    override suspend fun getBookByStableId(bookId: String): Result<SubjectBook> {
        return getCatalog().mapCatching { catalog ->
            catalog.grades
                .asSequence()
                .flatMap { it.books.asSequence() }
                .firstOrNull { it.stableId == bookId }
                ?: error("الكتاب المطلوب غير موجود: $bookId")
        }
    }

    override suspend fun getLessonByStableId(lessonId: String): Result<CurriculumLesson> {
        return getCatalog().mapCatching { catalog ->
            catalog.grades
                .asSequence()
                .flatMap { it.books.asSequence() }
                .flatMap { it.units.asSequence() }
                .flatMap { it.lessons.asSequence() }
                .firstOrNull { it.stableId == lessonId }
                ?: error("الدرس المطلوب غير موجود: $lessonId")
        }
    }

    override fun observeProgressForGrade(gradeNumber: Int): Flow<Map<String, ReadingProgressEntity>> {
        return readingProgressDao.observeProgressForGrade(gradeNumber)
            .map { list -> list.associateBy { it.lessonId } }
    }

    override fun observeProgressForBook(bookId: String): Flow<Map<String, ReadingProgressEntity>> {
        return readingProgressDao.observeProgressForBook(bookId)
            .map { list -> list.associateBy { it.lessonId } }
    }

    override fun observeProgressForLesson(lessonId: String): Flow<ReadingProgressEntity?> {
        return readingProgressDao.observeProgressForLesson(lessonId)
    }

    override suspend fun saveLessonProgress(
        lesson: CurriculumLesson,
        currentPageIndex: Int,
        markCompleted: Boolean
    ) {
        val totalPages = lesson.pages.size.coerceAtLeast(1)
        val clampedPage = currentPageIndex.coerceIn(0, totalPages - 1)
        val completed = markCompleted || (totalPages == 1 && clampedPage == 0 && markCompleted)
        readingProgressDao.upsertProgress(
            ReadingProgressEntity(
                lessonId = lesson.stableId,
                bookId = lesson.bookStableId,
                gradeNumber = lesson.gradeNumber,
                currentPageIndex = clampedPage,
                totalPages = totalPages,
                isCompleted = completed,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    override fun observeOfflinePackageForBook(bookId: String): Flow<OfflinePackageStatus> {
        return offlinePackageDao.observePackageForBook(bookId).map { entity ->
            when (entity?.statusName) {
                OfflinePackageStatus.DOWNLOADED_VERIFIED.name -> OfflinePackageStatus.DOWNLOADED_VERIFIED
                OfflinePackageStatus.CATALOG_STAGING_ONLY.name -> OfflinePackageStatus.CATALOG_STAGING_ONLY
                else -> OfflinePackageStatus.CATALOG_STAGING_ONLY
            }
        }
    }

    override suspend fun ensureBookOfflineManifestRecorded(
        book: SubjectBook,
        catalogVersion: String
    ) {
        offlinePackageDao.upsertPackage(
            OfflinePackageEntity(
                bookId = book.stableId,
                gradeNumber = book.gradeNumber,
                packageVersion = catalogVersion,
                statusName = OfflinePackageStatus.CATALOG_STAGING_ONLY.name,
                localDirectoryPath = null,
                bytesStored = 0L,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }
}
