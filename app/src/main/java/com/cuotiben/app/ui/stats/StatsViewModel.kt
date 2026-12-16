package com.cuotiben.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.data.KpStat
import com.cuotiben.app.data.Question
import com.cuotiben.app.data.QuestionRepository
import com.cuotiben.app.data.ReviewLog
import com.cuotiben.app.review.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** 某一天（dayStart 为当天 0 点时间戳）的计数值 */
data class DayCount(val dayStart: Long, val count: Int)

data class StatsUiState(
    val total: Int = 0,
    val mastered: Int = 0,
    val kpStats: List<KpStat> = emptyList(),
    val subjectCounts: List<Pair<String, Int>> = emptyList(),
    val volume7d: List<DayCount> = emptyList(),
    val heatmap: List<DayCount> = emptyList(),
    val masteryTrend: List<DayCount> = emptyList()
)

class StatsViewModel(private val repository: QuestionRepository) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = combine(
        repository.observeAll(),
        repository.observeKpStats(),
        repository.observeReviewLogs()
    ) { questions, kpStats, logs ->
        buildStats(questions, kpStats, logs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    private fun buildStats(
        questions: List<Question>,
        kpStats: List<KpStat>,
        logs: List<ReviewLog>
    ): StatsUiState {
        val today = DateUtils.startOfToday()
        val mastered = questions.count { it.status == Question.STATUS_MASTERED }
        val subjectCounts = questions.groupBy { it.subject }
            .map { (name, list) -> name to list.size }
            .sortedByDescending { it.second }

        val volume7d = (0..6).map { i ->
            val dayStart = today - (6 - i) * DateUtils.DAY_MILLIS
            DayCount(dayStart, logs.count { sameDay(it.reviewDate, dayStart) })
        }
        val heatmap = (HEATMAP_DAYS - 1 downTo 0).map { i ->
            val dayStart = today - i * DateUtils.DAY_MILLIS
            DayCount(dayStart, logs.count { sameDay(it.reviewDate, dayStart) })
        }
        // 每题首次「会」(rating=5) 的日期视为掌握起点，绘制累计掌握趋势
        val firstMastered = mutableMapOf<Long, Long>()
        logs.forEach { log ->
            if (log.rating == 5) firstMastered.putIfAbsent(log.questionId, log.reviewDate)
        }
        val masteryTrend = (HEATMAP_DAYS - 1 downTo 0).map { i ->
            val dayStart = today - i * DateUtils.DAY_MILLIS
            DayCount(dayStart, firstMastered.values.count { it <= dayStart })
        }

        return StatsUiState(
            total = questions.size,
            mastered = mastered,
            kpStats = kpStats,
            subjectCounts = subjectCounts,
            volume7d = volume7d,
            heatmap = heatmap,
            masteryTrend = masteryTrend
        )
    }

    private fun sameDay(millis: Long, dayStart: Long): Boolean =
        millis >= dayStart && millis < dayStart + DateUtils.DAY_MILLIS

    companion object {
        private const val HEATMAP_DAYS = 90

        fun factory(repository: QuestionRepository) = viewModelFactory {
            initializer { StatsViewModel(repository) }
        }
    }
}
