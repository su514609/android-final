package com.cuotiben.app.ui.fallback

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.data.Question
import com.cuotiben.app.databinding.ActivityManualFallbackBinding
import com.cuotiben.app.review.DateUtils
import com.cuotiben.app.ui.detail.QuestionDetailActivity
import java.io.File
import kotlinx.coroutines.launch

/** AI 解析失败兜底页：手动填写科目、知识点、答案、解析 */
class ManualFallbackActivity : AppCompatActivity() {

    private lateinit var binding: ActivityManualFallbackBinding
    private lateinit var imagePath: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityManualFallbackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        imagePath = intent.getStringExtra(EXTRA_IMAGE_PATH).orEmpty()
        val ocrText = intent.getStringExtra(EXTRA_OCR_TEXT).orEmpty()
        binding.etOcrText.setText(ocrText)
        if (imagePath.isNotBlank() && File(imagePath).exists()) {
            Glide.with(this).load(File(imagePath)).into(binding.ivQuestionImage)
        } else {
            binding.ivQuestionImage.setImageResource(R.drawable.ic_image)
        }

        binding.seekbarDifficulty.max = 4
        binding.seekbarDifficulty.progress = 2
        updateDifficultyLabel()
        binding.seekbarDifficulty.setOnSeekBarChangeListener(
            object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) =
                    updateDifficultyLabel()

                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
            }
        )

        loadSubjects()
        binding.btnSave.setOnClickListener { save() }
    }

    private fun updateDifficultyLabel() {
        binding.tvDifficultyValue.text =
            getString(R.string.manual_difficulty_format, binding.seekbarDifficulty.progress + 1)
    }

    private fun loadSubjects() {
        val app = application as App
        lifecycleScope.launch {
            val subjects = app.questionRepository.allSubjects().map { it.name }
            binding.etSubject.setAdapter(
                ArrayAdapter(this@ManualFallbackActivity, android.R.layout.simple_dropdown_item_1line, subjects)
            )
        }
    }

    private fun save() {
        val subject = binding.etSubject.text?.toString()?.trim().orEmpty()
        val knowledgePoints = binding.etKnowledgePoints.text?.toString()?.trim().orEmpty()
        if (subject.isBlank() || knowledgePoints.isBlank()) {
            Toast.makeText(this, R.string.manual_required, Toast.LENGTH_SHORT).show()
            return
        }
        val app = application as App
        val now = System.currentTimeMillis()
        val question = Question(
            imagePath = imagePath,
            ocrText = binding.etOcrText.text?.toString()?.trim().orEmpty(),
            answer = binding.etAnswer.text?.toString()?.trim().orEmpty(),
            analysis = binding.etAnalysis.text?.toString()?.trim().orEmpty(),
            knowledgePoints = knowledgePoints,
            subject = subject,
            difficulty = binding.seekbarDifficulty.progress + 1,
            dueDate = DateUtils.startOfToday(),
            createdAt = now
        )
        lifecycleScope.launch {
            val id = app.questionRepository.insert(question)
            startActivity(
                Intent(this@ManualFallbackActivity, QuestionDetailActivity::class.java)
                    .putExtra(QuestionDetailActivity.EXTRA_QUESTION_ID, id)
            )
            finish()
        }
    }

    companion object {
        const val EXTRA_IMAGE_PATH = "extra_image_path"
        const val EXTRA_OCR_TEXT = "extra_ocr_text"
    }
}
