package com.cuotiben.app.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.data.Question
import com.cuotiben.app.data.QuestionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ListUiState(
    val questions: List<Question> = emptyList(),
    val subjects: List<String> = emptyList(),
    val knowledgePoints: List<String> = emptyList(),
    val keyword: String = "",
    val subject: String? = null,
    val knowledgePoint: String? = null
)

class ListViewModel(private val repository: QuestionRepository) : ViewModel() {

    private val keyword = MutableStateFlow("")
    private val subject = MutableStateFlow<String?>(null)
    private val knowledgePoint = MutableStateFlow<String?>(null)

    private data class Filter(val keyword: String, val subject: String?, val knowledgePoint: String?)
    private data class SourceData(
        val questions: List<Question>,
        val subjects: List<String>,
        val knowledgePoints: List<String>
    )

    private val filter = combine(keyword, subject, knowledgePoint) { kw, subj, kp ->
        Filter(kw, subj, kp)
    }
    private val source = combine(
        repository.observeAll(),
        repository.observeSubjects(),
        repository.observeKpStats()
    ) { questions, subjects, kpStats ->
        SourceData(questions, subjects.map { it.name }, kpStats.map { it.name })
    }

    val uiState: StateFlow<ListUiState> = combine(source, filter) { data, f ->
        val filtered = data.questions.filter { q ->
            (f.subject == null || q.subject == f.subject) &&
                (f.knowledgePoint == null ||
                    q.knowledgePoints.split(',').map { it.trim() }.any { it == f.knowledgePoint }) &&
                (f.keyword.isBlank() || q.ocrText.contains(f.keyword, ignoreCase = true) ||
                    q.analysis.contains(f.keyword, ignoreCase = true))
        }
        ListUiState(
            questions = filtered,
            subjects = data.subjects,
            knowledgePoints = data.knowledgePoints,
            keyword = f.keyword,
            subject = f.subject,
            knowledgePoint = f.knowledgePoint
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListUiState())

    fun setKeyword(value: String) {
        keyword.value = value
    }

    fun setSubject(value: String?) {
        subject.value = value
    }

    fun setKnowledgePoint(value: String?) {
        knowledgePoint.value = value
    }

    companion object {
        fun factory(repository: QuestionRepository) = viewModelFactory {
            initializer { ListViewModel(repository) }
        }
    }
}
