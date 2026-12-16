package com.cuotiben.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.data.Question
import com.cuotiben.app.data.QuestionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionDetailViewModel(private val repository: QuestionRepository) : ViewModel() {

    private val questionId = MutableStateFlow(-1L)
    private val loaded = MutableStateFlow(false)

    val question: StateFlow<Question?> = questionId
        .flatMapLatest { id -> if (id <= 0) flowOf(null) else repository.observeQuestion(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isLoaded: Boolean get() = loaded.value

    fun load(id: Long) {
        questionId.value = id
        loaded.value = true
    }

    companion object {
        fun factory(repository: QuestionRepository) = viewModelFactory {
            initializer { QuestionDetailViewModel(repository) }
        }
    }
}
