package com.cuotiben.app.ui.stats

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.gridlayout.widget.GridLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.data.KpStat
import com.cuotiben.app.databinding.FragmentStatsBinding
import com.cuotiben.app.databinding.ItemKnowledgePointBinding
import com.cuotiben.app.review.DateUtils
import com.cuotiben.app.ui.review.ReviewActivity
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.util.Calendar
import kotlinx.coroutines.launch

/** 统计页：掌握度、知识点/科目分布、近 7 天复习量、累计掌握趋势、复习热力图 */
class StatsFragment : Fragment() {

    private var _binding: FragmentStatsBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val viewModel: StatsViewModel by viewModels {
        StatsViewModel.factory((requireActivity().application as App).questionRepository)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: StatsUiState) {
        if (state.total == 0) {
            binding.content.visibility = View.GONE
            binding.tvEmpty.visibility = View.VISIBLE
            return
        }
        binding.content.visibility = View.VISIBLE
        binding.tvEmpty.visibility = View.GONE

        binding.tvMasteryCount.text =
            getString(R.string.stats_mastery_format, state.mastered, state.total)
        binding.progressMastery.progress = state.mastered * 100 / state.total

        renderKpList(state.kpStats)
        renderSubjectList(state.subjectCounts)
        renderVolumeBar(state.volume7d)
        renderMasteryTrend(state.masteryTrend)
        renderHeatmap(state.heatmap)
    }

    private fun renderKpList(stats: List<KpStat>) {
        binding.llKpList.removeAllViews()
        if (stats.isEmpty()) return
        val maxCount = stats.maxOf { it.cnt }
        val inflater = LayoutInflater.from(requireContext())
        stats.forEach { kp ->
            val item = ItemKnowledgePointBinding.inflate(inflater, binding.llKpList, false)
            item.tvKpName.text = kp.name
            item.pbKp.max = maxCount
            item.pbKp.progress = kp.cnt
            val masteryPercent = if (kp.cnt == 0) 0 else kp.mastered * 100 / kp.cnt
            item.tvKpCount.text = getString(R.string.stats_kp_mastery_format, kp.cnt, masteryPercent)
            item.root.setOnClickListener {
                startActivity(
                    Intent(requireContext(), ReviewActivity::class.java)
                        .putExtra(ReviewActivity.EXTRA_KNOWLEDGE_POINT, kp.name)
                )
            }
            binding.llKpList.addView(item.root)
        }
    }

    private fun renderSubjectList(counts: List<Pair<String, Int>>) {
        binding.llSubjectList.removeAllViews()
        if (counts.isEmpty()) return
        val maxCount = counts.first().second
        val inflater = LayoutInflater.from(requireContext())
        counts.forEach { (name, count) ->
            val item = ItemKnowledgePointBinding.inflate(inflater, binding.llSubjectList, false)
            item.tvKpName.text = name
            item.pbKp.max = maxCount
            item.pbKp.progress = count
            item.tvKpCount.text = getString(R.string.stats_subject_count_format, count)
            binding.llSubjectList.addView(item.root)
        }
    }

    private fun renderVolumeBar(days: List<DayCount>) {
        val secondary = ContextCompat.getColor(requireContext(), R.color.color_text_secondary)
        val labels = days.map { formatShortDate(it.dayStart) }
        val entries = days.mapIndexed { i, d -> BarEntry(i.toFloat(), d.count.toFloat()) }
        val dataSet = BarDataSet(entries, "").apply {
            color = ContextCompat.getColor(requireContext(), R.color.color_primary)
            valueTextColor = secondary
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
                textColor = secondary
            }
            axisRight.isEnabled = false
            axisLeft.apply {
                axisMinimum = 0f
                textColor = secondary
                setDrawGridLines(false)
            }
            animateY(400)
            invalidate()
        }
    }

    private fun renderMasteryTrend(trend: List<DayCount>) {
        val secondary = ContextCompat.getColor(requireContext(), R.color.color_text_secondary)
        val entries = trend.mapIndexed { i, d -> Entry(i.toFloat(), d.count.toFloat()) }
        val dataSet = LineDataSet(entries, "").apply {
            color = ContextCompat.getColor(requireContext(), R.color.color_secondary)
            lineWidth = 2f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.HORIZONTAL_BEZIER
        }
        // 横轴只标注部分日期，避免拥挤
        val labels = trend.mapIndexed { i, d ->
            if (i % 15 == 0 || i == trend.lastIndex) formatShortDate(d.dayStart) else ""
        }
        binding.chartLine.apply {
            data = LineData(dataSet)
            description.isEnabled = false
            legend.isEnabled = false
            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                textColor = secondary
            }
            axisRight.isEnabled = false
            axisLeft.apply {
                axisMinimum = 0f
                textColor = secondary
                setDrawGridLines(false)
            }
            animateX(400)
            invalidate()
        }
    }

    private fun renderHeatmap(cells: List<DayCount>) {
        binding.llHeatmap.removeAllViews()
        if (cells.isEmpty()) return
        val context = requireContext()
        val density = resources.displayMetrics.density
        val cellPx = (16 * density).toInt()
        val marginPx = (2 * density).toInt()
        val baseColor = ContextCompat.getColor(context, R.color.color_divider)
        val primary = ContextCompat.getColor(context, R.color.color_primary)

        cells.forEach { cell ->
            val cellView = View(context)
            cellView.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(heatColor(baseColor, primary, cell.count))
            }
            val params = GridLayout.LayoutParams().apply {
                width = cellPx
                height = cellPx
                setMargins(marginPx, marginPx, marginPx, marginPx)
            }
            binding.llHeatmap.addView(cellView, params)
        }
    }

    private fun heatColor(base: Int, primary: Int, count: Int): Int = when {
        count <= 0 -> base
        count == 1 -> ColorUtils.setAlphaComponent(primary, 90)
        count == 2 -> ColorUtils.setAlphaComponent(primary, 160)
        else -> primary
    }

    private fun formatShortDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
