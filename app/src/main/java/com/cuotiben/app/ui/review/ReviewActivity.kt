package com.cuotiben.app.ui.review

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.data.Question
import com.cuotiben.app.databinding.ActivityReviewBinding
import com.cuotiben.app.review.DateUtils
import com.cuotiben.app.data.Sm2Scheduler
import com.cuotiben.app.ui.addSystemBarsPadding
import java.io.File
import kotlinx.coroutines.launch

/**
 * 复习模式页：逐题出题 → 显示答案 → 自评（不会/模糊/会）→ SM-2 更新 → 下一题。
 * 可通过 EXTRA_QUESTION_ID 指定单题复习。
 */
class ReviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReviewBinding
    private var queue: List<Question> = emptyList()
    private var index = 0
    private var answered = false
    private var knowledgePoint: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReviewBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.addSystemBarsPadding()

        binding.btnShowAnswer.setOnClickListener { revealAnswer() }
        binding.btnRateAgain.setOnClickListener { rate(Sm2Scheduler.RATING_AGAIN) }
        binding.btnRateFuzzy.setOnClickListener { rate(Sm2Scheduler.RATING_FUZZY) }
        binding.btnRateEasy.setOnClickListener { rate(Sm2Scheduler.RATING_EASY) }
        binding.btnFinish.setOnClickListener { finish() }

        val questionId = intent.getLongExtra(EXTRA_QUESTION_ID, -1L)
        knowledgePoint = intent.getStringExtra(EXTRA_KNOWLEDGE_POINT)
        loadQueue(questionId)
    }

    private fun loadQueue(questionId: Long) {
        val app = application as App
        lifecycleScope.launch {
            queue = when {
                questionId > 0 ->
                    app.questionRepository.getById(questionId)?.let { listOf(it) } ?: emptyList()
                knowledgePoint != null ->
                    app.questionRepository.query(knowledgePoint = knowledgePoint)
                else -> app.questionRepository.getDueQuestions(DateUtils.startOfToday())
            }
            render()
        }
    }

    private fun render() {
        if (queue.isEmpty()) {
            showEmptyState(getString(R.string.review_empty), getString(R.string.back))
            return
        }
        if (index >= queue.size) {
            showEmptyState(getString(R.string.review_done), getString(R.string.review_finish))
            return
        }
        binding.content.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE

        val q = queue[index]
        answered = false
        binding.tvProgress.text = getString(R.string.review_progress_format, index + 1, queue.size)
        binding.tvQuestionText.text = q.ocrText
        binding.tvSubject.text = knowledgePoint?.let { kp ->
            getString(R.string.review_kp_subject_format, kp, q.subject)
        } ?: q.subject
        if (q.imagePath.isNotBlank() && File(q.imagePath).exists()) {
            binding.ivQuestionImage.visibility = View.VISIBLE
            Glide.with(this).load(File(q.imagePath)).into(binding.ivQuestionImage)
        } else {
            binding.ivQuestionImage.visibility = View.GONE
        }

        binding.tvAnswer.visibility = View.GONE
        binding.tvAnalysis.visibility = View.GONE
        binding.btnShowAnswer.visibility = View.VISIBLE
        binding.ratingGroup.visibility = View.GONE
    }

    private fun revealAnswer() {
        answered = true
        val q = queue[index]
        binding.tvAnswer.text = q.answer
        binding.tvAnalysis.text = q.analysis
        binding.tvAnswer.visibility = View.VISIBLE
        binding.tvAnalysis.visibility = View.VISIBLE
        binding.btnShowAnswer.visibility = View.GONE
        binding.ratingGroup.visibility = View.VISIBLE
    }

    private fun rate(rating: Int) {
        if (!answered) return
        answered = false
        val q = queue[index]
        val app = application as App
        lifecycleScope.launch {
            app.questionRepository.updateReview(q, rating)
            index++
            render()
        }
    }

    private fun showEmptyState(message: String, buttonText: String) {
        binding.content.visibility = View.GONE
        binding.emptyState.visibility = View.VISIBLE
        binding.tvEmpty.text = message
        binding.btnFinish.text = buttonText
    }

    companion object {
        const val EXTRA_QUESTION_ID = "extra_question_id"
        const val EXTRA_KNOWLEDGE_POINT = "extra_knowledge_point"
    }
}
