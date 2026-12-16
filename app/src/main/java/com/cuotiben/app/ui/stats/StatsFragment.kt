package com.cuotiben.app.ui.stats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.databinding.FragmentStatsBinding
import com.cuotiben.app.review.DateUtils
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import java.util.Calendar
import kotlinx.coroutines.launch

/** 统计页：知识点分布饼图、近 7 天复习量柱状图、掌握度 */
class StatsFragment : Fragment() {

    private var _binding: FragmentStatsBinding? = null
    private val binding get() = requireNotNull(_binding)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        loadStats()
    }

    private fun loadStats() {
        viewLifecycleOwner.lifecycleScope.launch {
            val app = requireActivity().application as App
            val questions = app.questionRepository.getAll()
            val mastered = app.questionRepository.masteredCount()

            if (questions.isEmpty()) {
                binding.content.visibility = View.GONE
                binding.tvEmpty.visibility = View.VISIBLE
                return@launch
            }
            binding.content.visibility = View.VISIBLE
            binding.tvEmpty.visibility = View.GONE

            binding.tvMasteryCount.text =
                getString(R.string.stats_mastery_format, mastered, questions.size)
            binding.progressMastery.progress = mastered * 100 / questions.size

            renderKnowledgePointPie(questions)
            renderReviewVolumeBar(app)
        }
    }

    private fun renderKnowledgePointPie(questions: List<com.cuotiben.app.data.Question>) {
        val counts = mutableMapOf<String, Int>()
        questions.forEach { q ->
            q.knowledgePoints.split(',')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { kp -> counts[kp] = (counts[kp] ?: 0) + 1 }
        }
        val entries = counts.map { (kp, count) -> PieEntry(count.toFloat(), kp) }
        if (entries.isEmpty()) {
            binding.chartPie.clear()
            return
        }
        val dataSet = PieDataSet(entries, "").apply {
            colors = ColorTemplate.MATERIAL_COLORS.toList()
            valueTextSize = 12f
        }
        binding.chartPie.apply {
            data = PieData(dataSet)
            description.isEnabled = false
            legend.isEnabled = true
            setUsePercentValues(false)
            animateY(500)
            invalidate()
        }
    }

    private suspend fun renderReviewVolumeBar(app: App) {
        val since = DateUtils.startOfToday() - 6 * DateUtils.DAY_MILLIS
        val logs = app.questionRepository.reviewLogsSince(since)
        val counts = IntArray(7)
        logs.forEach { log ->
            val dayIndex = ((log.reviewDate - since) / DateUtils.DAY_MILLIS).toInt().coerceIn(0, 6)
            counts[dayIndex]++
        }
        val labels = (0..6).map { i ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = since + i * DateUtils.DAY_MILLIS
            }
            "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
        }
        val entries = counts.mapIndexed { i, c -> BarEntry(i.toFloat(), c.toFloat()) }
        val dataSet = BarDataSet(entries, "").apply {
            color = requireContext().getColor(R.color.color_primary)
            valueTextSize = 12f
        }
        binding.chartBar.apply {
            data = BarData(dataSet)
            description.isEnabled = false
            legend.isEnabled = false
            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
            }
            axisRight.isEnabled = false
            axisLeft.axisMinimum = 0f
            animateY(500)
            invalidate()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
