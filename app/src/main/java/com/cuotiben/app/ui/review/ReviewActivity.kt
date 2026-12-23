package com.cuotiben.app.ui.review

import android.content.res.ColorStateList
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.ai.AiResult
import com.cuotiben.app.ai.FailureReason
import com.cuotiben.app.ai.VariantQuestion
import com.cuotiben.app.data.Question
import com.cuotiben.app.data.Sm2Scheduler
import com.cuotiben.app.databinding.ActivityReviewBinding
import com.cuotiben.app.databinding.ItemReviewSummaryBinding
import com.cuotiben.app.review.DateUtils
import com.cuotiben.app.ui.addSystemBarsPadding
import com.google.android.material.button.MaterialButton
import java.io.File
import kotlinx.coroutines.launch

/**
 * 复习模式页：按范围组装队列 → 逐题出题 → 显示答案 → 自评（不会/模糊/会）→ SM-2 更新。
 * 自评只记录并高亮当前题，不自动换题；通过「上一题/下一题」按钮手动切换，
 * 回看已答题可直接改评，改评按复习前快照重算并替换本次复习记录。
 * 每题只有首次评分计入 SM-2；评「不会」的题会在本次队列稍后重新出现（最多重练 2 次），
 * 重练轮次只决定是否继续重练，不改写复习计划。队列结束后显示总结页。
 * 可通过 EXTRA_QUESTION_ID 指定单题、EXTRA_KNOWLEDGE_POINT 指定知识点，
 * 或 EXTRA_SCOPE / EXTRA_SUBJECT / EXTRA_LIMIT 组装今日到期、未掌握、随机抽题队列。
 */
class ReviewActivity : AppCompatActivity() {

    enum class Scope { DUE, UNMASTERED, RANDOM }

    private lateinit var binding: ActivityReviewBinding
    private val queue = mutableListOf<Question>()
    private var index = 0
    private var knowledgePoint: String? = null
    private var startedAt = 0L

    private val revealedPositions = mutableSetOf<Int>()
    private val ratingByPosition = mutableMapOf<Int, Int>()
    private val judgeChoiceByPosition = mutableMapOf<Int, Boolean>()
    private val firstPositionById = mutableMapOf<Long, Int>()
    private val firstRatingById = mutableMapOf<Long, Int>()
    private val firstReviewedAtById = mutableMapOf<Long, Long>()
    private val requeueCount = mutableMapOf<Long, Int>()
    private val myAnswers = mutableMapOf<Long, String>()

    /** 改评后作废的待重练副本位置（队列不移动下标，导航与进度统计时跳过） */
    private val cancelledPositions = mutableSetOf<Int>()

    /** 重练副本实际通过（非"不会"）的题目 id，用于总结页的重练通过数 */
    private val requeuePassedIds = mutableSetOf<Long>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReviewBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.addSystemBarsPadding()

        binding.btnShowAnswer.setOnClickListener { revealAnswer() }
        binding.btnRateAgain.setOnClickListener { rate(Sm2Scheduler.RATING_AGAIN) }
        binding.btnRateFuzzy.setOnClickListener { rate(Sm2Scheduler.RATING_FUZZY) }
        binding.btnRateEasy.setOnClickListener { rate(Sm2Scheduler.RATING_EASY) }
        binding.btnJudgeTrue.setOnClickListener { answerJudge(true) }
        binding.btnJudgeFalse.setOnClickListener { answerJudge(false) }
        binding.btnVariant.setOnClickListener { requestVariant() }
        binding.btnPrev.setOnClickListener {
            prevActivePos(index)?.let { target ->
                index = target
                render()
            }
        }
        binding.btnNext.setOnClickListener {
            if (index !in ratingByPosition) {
                Toast.makeText(this, R.string.review_rate_required, Toast.LENGTH_SHORT).show()
            } else {
                val next = nextActivePos(index)
                if (next == null) showSummary() else {
                    index = next
                    render()
                }
            }
        }
        binding.btnFinish.setOnClickListener { finish() }
        binding.btnSummaryDone.setOnClickListener { finish() }

        knowledgePoint = intent.getStringExtra(EXTRA_KNOWLEDGE_POINT)
        loadQueue()
    }

    private fun loadQueue() {
        val app = application as App
        val questionId = intent.getLongExtra(EXTRA_QUESTION_ID, -1L)
        val scope = intent.getStringExtra(EXTRA_SCOPE)
            ?.let { name -> Scope.entries.firstOrNull { it.name == name } } ?: Scope.DUE
        val subject = intent.getStringExtra(EXTRA_SUBJECT)
        val limit = intent.getIntExtra(EXTRA_LIMIT, DEFAULT_RANDOM_LIMIT)
        lifecycleScope.launch {
            val all = app.questionRepository.getAll()
            queue.addAll(
                when {
                    questionId > 0 -> all.filter { it.id == questionId }
                    knowledgePoint != null -> app.questionRepository.query(knowledgePoint = knowledgePoint)
                    else -> {
                        val pool = all.filter { subject == null || it.subject == subject }
                        when (scope) {
                            Scope.DUE -> pool.filter { it.dueDate <= DateUtils.startOfToday() }.sortedBy { it.dueDate }
                            Scope.UNMASTERED -> pool.filter { it.status != Question.STATUS_MASTERED }.sortedBy { it.dueDate }
                            Scope.RANDOM -> pool.shuffled().take(limit)
                        }
                    }
                }
            )
            queue.distinctBy { it.id }.forEachIndexed { position, q ->
                firstPositionById[q.id] = position
            }
            startedAt = System.currentTimeMillis()
            render()
        }
    }

    private fun render() {
        if (queue.isEmpty()) {
            showEmptyState(getString(R.string.review_empty), getString(R.string.back))
            return
        }
        if (index >= queue.size) {
            showSummary()
            return
        }
        if (index in cancelledPositions) {
            val fallback = nextActivePos(index) ?: prevActivePos(index)
            if (fallback == null) {
                showSummary()
                return
            }
            index = fallback
        }
        binding.content.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE
        binding.summaryState.visibility = View.GONE

        val pos = index
        val q = queue[pos]
        val revealed = pos in revealedPositions
        val firstPosition = firstPositionById[q.id] ?: pos
        val activePositions = activePositions()
        binding.tvProgress.text = getString(
            R.string.review_progress_format, activePositions.indexOf(pos) + 1, activePositions.size
        )
        binding.tvRequeueTag.visibility = if (firstPosition != pos) View.VISIBLE else View.GONE
        binding.tvSubject.text = listOfNotNull(knowledgePoint, q.subject, q.questionType).joinToString(" · ")
        binding.tvQuestionText.text = q.ocrText
        if (q.imagePath.isNotBlank() && File(q.imagePath).exists()) {
            binding.ivQuestionImage.visibility = View.VISIBLE
            Glide.with(this).load(File(q.imagePath)).into(binding.ivQuestionImage)
        } else {
            binding.ivQuestionImage.visibility = View.GONE
        }

        when (q.questionType) {
            Question.TYPE_JUDGE -> {
                binding.llJudgeGroup.visibility = View.VISIBLE
                binding.llShortAnswerGroup.visibility = View.GONE
                binding.btnShowAnswer.visibility = View.GONE
                val chosen = judgeChoiceByPosition[pos]
                if (chosen != null) {
                    val correct = chosen == judgeAnswerIsTrue(q.answer)
                    showJudgeResult(correct)
                    binding.btnJudgeTrue.isEnabled = false
                    binding.btnJudgeFalse.isEnabled = false
                } else {
                    binding.tvJudgeResult.visibility = View.GONE
                    binding.btnJudgeTrue.isEnabled = true
                    binding.btnJudgeFalse.isEnabled = true
                }
            }
            Question.TYPE_SHORT_ANSWER -> {
                binding.llJudgeGroup.visibility = View.GONE
                binding.llShortAnswerGroup.visibility = View.VISIBLE
                binding.etMyAnswer.setText(myAnswers[q.id].orEmpty())
                binding.btnShowAnswer.visibility = if (revealed) View.GONE else View.VISIBLE
            }
            else -> {
                binding.llJudgeGroup.visibility = View.GONE
                binding.llShortAnswerGroup.visibility = View.GONE
                binding.btnShowAnswer.visibility = if (revealed) View.GONE else View.VISIBLE
            }
        }

        if (revealed) {
            val mine = myAnswers[q.id].orEmpty()
            binding.tvMyAnswer.text = getString(R.string.review_my_answer_format, mine)
            binding.tvMyAnswer.visibility =
                if (q.questionType == Question.TYPE_SHORT_ANSWER && mine.isNotBlank()) View.VISIBLE else View.GONE
            binding.tvAnswer.text = q.answer
            binding.tvAnalysis.text = q.analysis
            binding.tvAnswer.visibility = View.VISIBLE
            binding.tvAnalysis.visibility = View.VISIBLE
            binding.ratingGroup.visibility = View.VISIBLE
            highlightRatings(ratingByPosition[pos])
        } else {
            binding.tvMyAnswer.visibility = View.GONE
            binding.tvAnswer.visibility = View.GONE
            binding.tvAnalysis.visibility = View.GONE
            binding.ratingGroup.visibility = View.GONE
        }
        binding.btnVariant.isEnabled = true
        binding.btnVariant.setText(R.string.review_variant)
        updateNavButtons()
    }

    private fun highlightRatings(selected: Int?) {
        binding.btnRateAgain.alpha = if (selected == Sm2Scheduler.RATING_AGAIN) 1f else RATING_DIM_ALPHA
        binding.btnRateFuzzy.alpha = if (selected == Sm2Scheduler.RATING_FUZZY) 1f else RATING_DIM_ALPHA
        binding.btnRateEasy.alpha = if (selected == Sm2Scheduler.RATING_EASY) 1f else RATING_DIM_ALPHA
    }

    private fun updateNavButtons() {
        binding.btnPrev.isEnabled = prevActivePos(index) != null
        binding.btnNext.text = getString(
            if (nextActivePos(index) == null) R.string.review_finish else R.string.review_next
        )
    }

    /** 未作废（cancelledPositions 之外）的队列下标 */
    private fun activePositions(): List<Int> = queue.indices.filter { it !in cancelledPositions }

    private fun nextActivePos(from: Int): Int? =
        ((from + 1) until queue.size).firstOrNull { it !in cancelledPositions }

    private fun prevActivePos(from: Int): Int? =
        (from - 1 downTo 0).firstOrNull { it !in cancelledPositions }

    private fun revealAnswer() {
        if (index >= queue.size) return
        val q = queue[index]
        revealedPositions.add(index)
        if (q.questionType == Question.TYPE_SHORT_ANSWER) {
            myAnswers[q.id] = binding.etMyAnswer.text?.toString()?.trim().orEmpty()
        }
        render()
    }

    private fun answerJudge(chosenTrue: Boolean) {
        if (index >= queue.size || index in judgeChoiceByPosition) return
        judgeChoiceByPosition[index] = chosenTrue
        val q = queue[index]
        val correct = chosenTrue == judgeAnswerIsTrue(q.answer)
        showJudgeResult(correct)
        binding.btnJudgeTrue.isEnabled = false
        binding.btnJudgeFalse.isEnabled = false
        revealAnswer()
    }

    private fun showJudgeResult(correct: Boolean) {
        binding.tvJudgeResult.text = getString(
            if (correct) R.string.review_judge_result_correct else R.string.review_judge_result_wrong
        )
        binding.tvJudgeResult.setTextColor(
            ContextCompat.getColor(this, if (correct) R.color.color_rating_easy else R.color.color_rating_again)
        )
        binding.tvJudgeResult.visibility = View.VISIBLE
    }

    /** 否定词优先匹配，避免「不正确」被当作「正确」；单个字母只在完全相等时采用 */
    private fun judgeAnswerIsTrue(answer: String): Boolean {
        val a = answer.trim().lowercase()
        val falseMarkers = listOf("错误", "不正确", "不对", "错", "×", "✗", "false", "否")
        val trueMarkers = listOf("正确", "对", "√", "✓", "true", "是")
        return when {
            falseMarkers.any { a.contains(it) } -> false
            a == "f" -> false
            trueMarkers.any { a.contains(it) } -> true
            a == "t" -> true
            else -> false
        }
    }

    private fun rate(rating: Int) {
        if (index >= queue.size || index !in revealedPositions) return
        val pos = index
        val q = queue[pos]
        val previous = ratingByPosition[pos]
        val firstPosition = firstPositionById[q.id] ?: pos
        ratingByPosition[pos] = rating
        if (firstPosition == pos) {
            val reviewedAt = System.currentTimeMillis()
            val app = application as App
            lifecycleScope.launch {
                app.questionRepository.updateReview(q, rating, reviewedAt, firstReviewedAtById[q.id])
            }
            firstRatingById[q.id] = rating
            firstReviewedAtById[q.id] = reviewedAt
            if (rating != Sm2Scheduler.RATING_AGAIN && previous == Sm2Scheduler.RATING_AGAIN) {
                cancelPendingRequeues(q.id, resetCount = true)
            }
        } else {
            // 重练副本只记录是否通过，不改写复习计划
            if (rating == Sm2Scheduler.RATING_AGAIN) {
                requeuePassedIds.remove(q.id)
            } else {
                requeuePassedIds.add(q.id)
            }
            if (rating != Sm2Scheduler.RATING_AGAIN && previous == Sm2Scheduler.RATING_AGAIN) {
                cancelPendingRequeues(q.id, resetCount = false)
            }
        }
        if (rating == Sm2Scheduler.RATING_AGAIN && previous != Sm2Scheduler.RATING_AGAIN) {
            val times = (requeueCount[q.id] ?: 0) + 1
            if (times <= MAX_REQUEUE) {
                requeueCount[q.id] = times
                insertRequeueCopy(minOf(pos + 1 + REQUEUE_GAP, queue.size), q)
            }
        }
        render()
    }

    /**
     * 在指定下标插入重练副本。队列整体后移，需同步平移所有按位置记录的作答状态，
     * 避免回看改评后再插入副本时状态错位到其他题目上。
     */
    private fun insertRequeueCopy(insertAt: Int, q: Question) {
        queue.add(insertAt, q)

        fun <T> shiftPositions(map: MutableMap<Int, T>) {
            val moved = map.filterKeys { it >= insertAt }
            moved.keys.forEach { map.remove(it) }
            moved.forEach { (pos, value) -> map[pos + 1] = value }
        }
        fun shiftSet(set: MutableSet<Int>) {
            val moved = set.filter { it >= insertAt }
            set.removeAll(moved.toSet())
            set.addAll(moved.map { it + 1 })
        }

        shiftPositions(ratingByPosition)
        shiftPositions(judgeChoiceByPosition)
        shiftSet(revealedPositions)
        shiftSet(cancelledPositions)
        firstPositionById.entries
            .filter { it.value >= insertAt }
            .forEach { it.setValue(it.value + 1) }
    }

    /**
     * 撤销尚未作答的本题重练副本：改评离开「不会」后，之前排入队列的副本不再出现。
     * resetCount 为 true 表示从首次评分改评，同时清空重练次数与通过标记。
     */
    private fun cancelPendingRequeues(questionId: Long, resetCount: Boolean) {
        for (p in (index + 1) until queue.size) {
            if (queue[p].id == questionId && p !in ratingByPosition && p !in cancelledPositions) {
                cancelledPositions.add(p)
            }
        }
        requeuePassedIds.remove(questionId)
        if (resetCount) requeueCount.remove(questionId)
    }

    private fun showSummary() {
        binding.content.visibility = View.GONE
        binding.emptyState.visibility = View.GONE
        binding.summaryState.visibility = View.VISIBLE

        val firstRated = queue.distinctBy { it.id }.mapNotNull { q -> firstRatingById[q.id]?.let { q to it } }
        val ratingCounts = IntArray(3)
        firstRated.forEach { (_, rating) -> ratingCounts[ratingIndex(rating)]++ }
        val elapsed = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
        val requeuedPassed = firstRated.count { (q, _) -> q.id in requeuePassedIds }
        binding.tvSummaryCount.text = getString(R.string.summary_count_format, firstRated.size, requeuedPassed)
        binding.tvSummaryRating.text = getString(
            R.string.summary_rating_format, ratingCounts[0], ratingCounts[1], ratingCounts[2]
        )
        binding.tvSummaryTime.text = getString(R.string.summary_time_format, elapsed / 60, elapsed % 60)

        binding.llSummaryList.removeAllViews()
        val inflater = LayoutInflater.from(this)
        firstRated.forEach { (q, rating) ->
            val row = ItemReviewSummaryBinding.inflate(inflater, binding.llSummaryList, false)
            row.tvSummaryRating.text = getString(ratingLabel(rating))
            row.tvSummaryRating.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, ratingColor(rating)))
            row.tvSummaryQuestion.text =
                getString(R.string.summary_item_format, q.subject, q.ocrText.replace('\n', ' '))
            row.tvSummaryRequeue.visibility =
                if ((requeueCount[q.id] ?: 0) > 0) View.VISIBLE else View.GONE
            binding.llSummaryList.addView(row.root)
        }
    }

    private fun ratingIndex(rating: Int): Int = when (rating) {
        Sm2Scheduler.RATING_FUZZY -> 1
        Sm2Scheduler.RATING_EASY -> 2
        else -> 0
    }

    private fun ratingLabel(rating: Int): Int = when (rating) {
        Sm2Scheduler.RATING_FUZZY -> R.string.review_rate_fuzzy
        Sm2Scheduler.RATING_EASY -> R.string.review_rate_easy
        else -> R.string.review_rate_again
    }

    private fun ratingColor(rating: Int): Int = when (rating) {
        Sm2Scheduler.RATING_FUZZY -> R.color.color_rating_fuzzy
        Sm2Scheduler.RATING_EASY -> R.color.color_rating_easy
        else -> R.color.color_rating_again
    }

    private fun requestVariant() {
        if (index >= queue.size) return
        val q = queue[index]
        val app = application as App
        binding.btnVariant.isEnabled = false
        binding.btnVariant.setText(R.string.review_variant_loading)
        lifecycleScope.launch {
            val result = app.aiService.generateVariant(q)
            if (isFinishing || isDestroyed) return@launch
            binding.btnVariant.isEnabled = true
            binding.btnVariant.setText(R.string.review_variant)
            when (result) {
                is AiResult.Success -> showVariantDialog(result.data)
                is AiResult.Failure -> Toast.makeText(
                    this@ReviewActivity,
                    if (result.reason == FailureReason.NO_API_KEY) R.string.api_key_missing
                    else R.string.review_variant_failed,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showVariantDialog(v: VariantQuestion) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_variant_question, null)
        dialogView.findViewById<TextView>(R.id.tv_variant_question).text = v.question
        val tvAnswer = dialogView.findViewById<TextView>(R.id.tv_variant_answer)
        tvAnswer.text = getString(R.string.review_variant_answer_format, v.answer, v.analysis)
        val btnShow = dialogView.findViewById<MaterialButton>(R.id.btn_variant_show_answer)
        btnShow.setOnClickListener {
            tvAnswer.visibility = View.VISIBLE
            btnShow.visibility = View.GONE
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.review_variant_title)
            .setView(dialogView)
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun showEmptyState(message: String, buttonText: String) {
        binding.content.visibility = View.GONE
        binding.emptyState.visibility = View.VISIBLE
        binding.summaryState.visibility = View.GONE
        binding.tvEmpty.text = message
        binding.btnFinish.text = buttonText
    }

    companion object {
        const val EXTRA_QUESTION_ID = "extra_question_id"
        const val EXTRA_KNOWLEDGE_POINT = "extra_knowledge_point"
        const val EXTRA_SCOPE = "extra_scope"
        const val EXTRA_SUBJECT = "extra_subject"
        const val EXTRA_LIMIT = "extra_limit"
        private const val DEFAULT_RANDOM_LIMIT = 10
        private const val MAX_REQUEUE = 2
        private const val REQUEUE_GAP = 2
        private const val RATING_DIM_ALPHA = 0.5f
    }
}
