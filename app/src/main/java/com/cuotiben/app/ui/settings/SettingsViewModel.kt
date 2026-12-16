package com.cuotiben.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.data.QuestionRepository
import com.cuotiben.app.data.Subject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SettingsViewModel(private val repository: QuestionRepository) : ViewModel() {

    val subjects: StateFlow<List<Subject>> = repository.observeSubjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        fun factory(repository: QuestionRepository) = viewModelFactory {
            initializer { SettingsViewModel(repository) }
        }
    }
}
