package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.db.ReadingProgressEntity
import com.example.data.model.GradeCurriculum
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

sealed interface GradeHomeUiState {
    data object Loading : GradeHomeUiState
    data class Success(
        val gradeCurriculum: GradeCurriculum,
        val catalogNoticeAr: String,
        val catalogVersion: String,
        val progressByLessonId: Map<String, ReadingProgressEntity>
    ) : GradeHomeUiState

    data class Error(val messageAr: String) : GradeHomeUiState
}

class GradeHomeViewModel(
    private val gradeNumber: Int,
    private val curriculumRepository: CurriculumRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<GradeHomeUiState>(GradeHomeUiState.Loading)
    val uiState: StateFlow<GradeHomeUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadGradeData()
    }

    fun loadGradeData() {
        loadJob?.cancel()
        _uiState.value = GradeHomeUiState.Loading
        loadJob = viewModelScope.launch {
            val catalogFlow = flow {
                val catalog = curriculumRepository.getCatalog().getOrThrow()
                val grade = catalog.grades.firstOrNull { it.gradeNumber == gradeNumber }
                    ?: error("تعذر العثور على بيانات الصف الدراسي")
                emit(Triple(grade, catalog.noticeAr, catalog.catalogVersion))
            }

            combine(
                catalogFlow,
                curriculumRepository.observeProgressForGrade(gradeNumber)
            ) { (grade, notice, version), progressMap ->
                GradeHomeUiState.Success(
                    gradeCurriculum = grade,
                    catalogNoticeAr = notice,
                    catalogVersion = version,
                    progressByLessonId = progressMap
                ) as GradeHomeUiState
            }.catch { throwable ->
                emit(
                    GradeHomeUiState.Error(
                        throwable.message ?: "تعذر تحميل مواد الصف الدراسي"
                    )
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    companion object {
        fun factory(
            gradeNumber: Int,
            curriculumRepository: CurriculumRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GradeHomeViewModel(gradeNumber, curriculumRepository) as T
            }
        }
    }
}
