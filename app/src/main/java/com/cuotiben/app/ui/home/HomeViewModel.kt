package com.cuotiben.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.data.Question
import com.cuotiben.app.data.QuestionRepository
import com.cuotiben.app.review.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val dueCount: Int = 0,
    val total: Int = 0,
    val mastered: Int = 0
)

class HomeViewModel(private val repository: QuestionRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = repository.observeAll()
        .map { questions ->
            val today = DateUtils.startOfToday()
            HomeUiState(
                dueCount = questions.count { it.dueDate <= today },
                total = questions.size,
                mastered = questions.count { it.status == Question.STATUS_MASTERED }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    companion object {
        fun factory(repository: QuestionRepository) = viewModelFactory {
            initializer { HomeViewModel(repository) }
        }
    }
}
