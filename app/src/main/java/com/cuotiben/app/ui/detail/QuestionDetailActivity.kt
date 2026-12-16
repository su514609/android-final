package com.cuotiben.app.ui.detail

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.databinding.ActivityQuestionDetailBinding
import com.cuotiben.app.review.DateUtils
import com.cuotiben.app.ui.fallback.ManualFallbackActivity
import com.cuotiben.app.ui.review.ReviewActivity
import java.io.File
import kotlinx.coroutines.launch

/** 错题详情页：图片、题干、答案、解析、知识点、复习入口 */
class QuestionDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuestionDetailBinding
    private var questionId = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuestionDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        questionId = intent.getLongExtra(EXTRA_QUESTION_ID, -1L)
        if (questionId <= 0) {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (questionId > 0) {
            loadQuestion(questionId)
        }
    }

    private fun loadQuestion(questionId: Long) {
        val app = application as App
        lifecycleScope.launch {
            val q = app.questionRepository.getById(questionId) ?: run {
                finish()
                return@launch
            }
            binding.tvQuestionText.text = q.ocrText
            binding.tvAnswer.text = q.answer.ifBlank { getString(R.string.detail_empty) }
            binding.tvAnalysis.text = q.analysis.ifBlank { getString(R.string.detail_empty) }
            binding.tvKnowledgePoints.text = q.knowledgePoints.ifBlank { getString(R.string.detail_empty) }
            binding.tvSubject.text = q.subject
            binding.tvDifficulty.text = getString(R.string.detail_difficulty_format, q.difficulty)
            binding.tvStatus.text = q.status
            binding.tvNextReview.text = DateUtils.formatDate(q.dueDate)

            if (q.imagePath.isNotBlank() && File(q.imagePath).exists()) {
                binding.ivQuestionImage.visibility = View.VISIBLE
                Glide.with(this@QuestionDetailActivity).load(File(q.imagePath)).into(binding.ivQuestionImage)
            } else {
                binding.ivQuestionImage.visibility = View.GONE
            }

            binding.btnEdit.setOnClickListener {
                startActivity(
                    Intent(this@QuestionDetailActivity, ManualFallbackActivity::class.java)
                        .putExtra(ManualFallbackActivity.EXTRA_QUESTION_ID, q.id)
                )
            }

            binding.btnReviewNow.setOnClickListener {
                startActivity(
                    Intent(this@QuestionDetailActivity, ReviewActivity::class.java)
                        .putExtra(ReviewActivity.EXTRA_QUESTION_ID, q.id)
                )
            }
        }
    }

    companion object {
        const val EXTRA_QUESTION_ID = "extra_question_id"
    }
}
