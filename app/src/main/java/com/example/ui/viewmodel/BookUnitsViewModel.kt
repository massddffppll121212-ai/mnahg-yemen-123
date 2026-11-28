package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.db.ReadingProgressEntity
import com.example.data.model.OfflinePackageStatus
import com.example.data.model.SubjectBook
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

sealed interface BookUnitsUiState {
    data object Loading : BookUnitsUiState
    data class Success(
        val book: SubjectBook,
        val progressByLessonId: Map<String, ReadingProgressEntity>,
        val offlineStatus: OfflinePackageStatus
    ) : BookUnitsUiState

    data class Error(val messageAr: String) : BookUnitsUiState
}

class BookUnitsViewModel(
    private val bookId: String,
    private val curriculumRepository: CurriculumRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<BookUnitsUiState>(BookUnitsUiState.Loading)
    val uiState: StateFlow<BookUnitsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadBook()
    }

    fun loadBook() {
        loadJob?.cancel()
        _uiState.value = BookUnitsUiState.Loading
        loadJob = viewModelScope.launch {
            val bookFlow = flow {
                val catalog = curriculumRepository.getCatalog().getOrThrow()
                val book = curriculumRepository.getBookByStableId(bookId).getOrThrow()
                curriculumRepository.ensureBookOfflineManifestRecorded(book, catalog.catalogVersion)
                emit(book)
            }

            combine(
                bookFlow,
                curriculumRepository.observeProgressForBook(bookId),
                curriculumRepository.observeOfflinePackageForBook(bookId)
            ) { book, progressMap, offlineStatus ->
                BookUnitsUiState.Success(
                    book = book,
                    progressByLessonId = progressMap,
                    offlineStatus = offlineStatus
                ) as BookUnitsUiState
            }.catch { throwable ->
                emit(
                    BookUnitsUiState.Error(
                        throwable.message ?: "تعذر تحميل وحدات المادة"
                    )
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    companion object {
        fun factory(
            bookId: String,
            curriculumRepository: CurriculumRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BookUnitsViewModel(bookId, curriculumRepository) as T
            }
        }
    }
}
