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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionDetailViewModel(private val repository: QuestionRepository) : ViewModel() {

    private val questionId = MutableStateFlow(-1L)
    private val loaded = MutableStateFlow(false)

    val question: StateFlow<Question?> = questionId
        .flatMapLatest { id ->
            val source = if (id <= 0) flowOf(null) else repository.observeQuestion(id)
            source.onEach { loaded.value = true }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isLoaded: Boolean get() = loaded.value

    fun load(id: Long) {
        loaded.value = false
        questionId.value = id
    }

    companion object {
        fun factory(repository: QuestionRepository) = viewModelFactory {
            initializer { QuestionDetailViewModel(repository) }
        }
    }
}
