package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.GradePreferencesRepository
import com.example.data.local.PreferencesLoadState
import com.example.data.model.CurriculumLesson
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

sealed interface LessonReaderUiState {
    data object Loading : LessonReaderUiState
    data class Success(
        val lesson: CurriculumLesson,
        val currentPageIndex: Int,
        val isCompleted: Boolean,
        val fontScale: Float
    ) : LessonReaderUiState

    data class Error(val messageAr: String) : LessonReaderUiState
}

class LessonReaderViewModel(
    private val lessonId: String,
    private val curriculumRepository: CurriculumRepository,
    private val gradePreferencesRepository: GradePreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LessonReaderUiState>(LessonReaderUiState.Loading)
    val uiState: StateFlow<LessonReaderUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var hasInitializedProgress = false

    init {
        loadLesson()
    }

    fun loadLesson() {
        loadJob?.cancel()
        _uiState.value = LessonReaderUiState.Loading
        loadJob = viewModelScope.launch {
            val lessonFlow = flow {
                val lesson = curriculumRepository.getLessonByStableId(lessonId).getOrThrow()
                if (!hasInitializedProgress) {
                    val existing = curriculumRepository.observeProgressForLesson(lessonId).first()
                    if (existing == null) {
                        curriculumRepository.saveLessonProgress(
                            lesson = lesson,
                            currentPageIndex = 0,
                            markCompleted = false
                        )
                    }
                    hasInitializedProgress = true
                }
                emit(lesson)
            }

            combine(
                lessonFlow,
                curriculumRepository.observeProgressForLesson(lessonId),
                gradePreferencesRepository.preferencesState
            ) { lesson, progress, prefsState ->
                val fontScale = when (prefsState) {
                    is PreferencesLoadState.Ready -> prefsState.preferences.readerFontScale
                    PreferencesLoadState.Loading -> 1.0f
                }
                val totalPages = lesson.pages.size.coerceAtLeast(1)
                val pageIndex = (progress?.currentPageIndex ?: 0).coerceIn(0, totalPages - 1)
                LessonReaderUiState.Success(
                    lesson = lesson,
                    currentPageIndex = pageIndex,
                    isCompleted = progress?.isCompleted ?: false,
                    fontScale = fontScale
                ) as LessonReaderUiState
            }.catch { throwable ->
                emit(
                    LessonReaderUiState.Error(
                        throwable.message ?: "تعذر فتح الدرس المطلوب"
                    )
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun goToPage(pageIndex: Int) {
        val current = _uiState.value as? LessonReaderUiState.Success ?: return
        val maxIndex = (current.lesson.pages.size - 1).coerceAtLeast(0)
        val target = pageIndex.coerceIn(0, maxIndex)
        viewModelScope.launch {
            curriculumRepository.saveLessonProgress(
                lesson = current.lesson,
                currentPageIndex = target,
                markCompleted = current.isCompleted
            )
        }
    }

    fun markCompleted() {
        val current = _uiState.value as? LessonReaderUiState.Success ?: return
        viewModelScope.launch {
            curriculumRepository.saveLessonProgress(
                lesson = current.lesson,
                currentPageIndex = current.currentPageIndex,
                markCompleted = true
            )
        }
    }

    fun increaseFontScale() {
        val current = _uiState.value as? LessonReaderUiState.Success ?: return
        viewModelScope.launch {
            gradePreferencesRepository.saveReaderFontScale(current.fontScale + 0.1f)
        }
    }

    fun decreaseFontScale() {
        val current = _uiState.value as? LessonReaderUiState.Success ?: return
        viewModelScope.launch {
            gradePreferencesRepository.saveReaderFontScale(current.fontScale - 0.1f)
        }
    }

    companion object {
        fun factory(
            lessonId: String,
            curriculumRepository: CurriculumRepository,
            gradePreferencesRepository: GradePreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LessonReaderViewModel(
                    lessonId = lessonId,
                    curriculumRepository = curriculumRepository,
                    gradePreferencesRepository = gradePreferencesRepository
                ) as T
            }
        }
    }
}
