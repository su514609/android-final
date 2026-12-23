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
import com.cuotiben.app.ui.addSystemBarsPadding
import com.cuotiben.app.ui.detail.QuestionDetailActivity
import java.io.File
import kotlinx.coroutines.launch

/** AI 解析失败兜底页：手动填写科目、知识点、答案、解析；传入 EXTRA_QUESTION_ID 时为编辑模式 */
class ManualFallbackActivity : AppCompatActivity() {

    private lateinit var binding: ActivityManualFallbackBinding
    private lateinit var imagePath: String
    private var editQuestionId = -1L
    private var saving = false
    private lateinit var questionTypes: List<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityManualFallbackBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.addSystemBarsPadding()

        editQuestionId = intent.getLongExtra(EXTRA_QUESTION_ID, -1L)

        binding.seekbarDifficulty.max = 4
        updateDifficultyLabel()
        binding.seekbarDifficulty.setOnSeekBarChangeListener(
            object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) =
                    updateDifficultyLabel()

                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
            }
        )

        questionTypes = resources.getStringArray(R.array.question_types).toList()
        binding.spQuestionType.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, questionTypes
        ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        loadSubjects()
        binding.btnSave.setOnClickListener { save() }

        if (editQuestionId > 0) {
            binding.tvTitle.setText(R.string.manual_edit_title)
            loadQuestionForEdit()
        } else {
            imagePath = intent.getStringExtra(EXTRA_IMAGE_PATH).orEmpty()
            val ocrText = intent.getStringExtra(EXTRA_OCR_TEXT).orEmpty()
            binding.etOcrText.setText(ocrText)
            binding.seekbarDifficulty.progress = 2
            showImage(imagePath)
        }
    }

    private fun loadQuestionForEdit() {
        val app = application as App
        lifecycleScope.launch {
            val q = app.questionRepository.getById(editQuestionId) ?: run {
                finish()
                return@launch
            }
            imagePath = q.imagePath
            binding.etOcrText.setText(q.ocrText)
            binding.etSubject.setText(q.subject)
            binding.etKnowledgePoints.setText(q.knowledgePoints)
            binding.etAnswer.setText(q.answer)
            binding.etAnalysis.setText(q.analysis)
            binding.spQuestionType.setSelection(questionTypes.indexOf(q.questionType).coerceAtLeast(0))
            binding.seekbarDifficulty.progress = (q.difficulty - 1).coerceIn(0, 4)
            showImage(imagePath)
        }
    }

    private fun showImage(path: String) {
        if (path.isNotBlank() && File(path).exists()) {
            Glide.with(this).load(File(path)).into(binding.ivQuestionImage)
        } else {
            binding.ivQuestionImage.setImageResource(R.drawable.ic_image)
        }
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
        if (saving) return
        val subject = binding.etSubject.text?.toString()?.trim().orEmpty()
        val knowledgePoints = binding.etKnowledgePoints.text?.toString()?.trim().orEmpty()
        if (subject.isBlank() || knowledgePoints.isBlank()) {
            Toast.makeText(this, R.string.manual_required, Toast.LENGTH_SHORT).show()
            return
        }
        val app = application as App
        val ocrText = binding.etOcrText.text?.toString()?.trim().orEmpty()
        val answer = binding.etAnswer.text?.toString()?.trim().orEmpty()
        val analysis = binding.etAnalysis.text?.toString()?.trim().orEmpty()
        val difficulty = binding.seekbarDifficulty.progress + 1
        val questionType = questionTypes.getOrNull(binding.spQuestionType.selectedItemPosition)
            ?: Question.TYPE_CHOICE

        if (editQuestionId > 0) {
            saving = true
            lifecycleScope.launch {
                val existing = app.questionRepository.getById(editQuestionId) ?: run {
                    saving = false
                    finish()
                    return@launch
                }
                app.questionRepository.update(
                    existing.copy(
                        ocrText = ocrText,
                        questionType = questionType,
                        answer = answer,
                        analysis = analysis,
                        knowledgePoints = knowledgePoints,
                        subject = subject,
                        difficulty = difficulty
                    )
                )
                Toast.makeText(this@ManualFallbackActivity, R.string.manual_saved, Toast.LENGTH_SHORT).show()
                finish()
            }
            return
        }

        saving = true
        val now = System.currentTimeMillis()
        val question = Question(
            imagePath = imagePath,
            ocrText = ocrText,
            questionType = questionType,
            answer = answer,
            analysis = analysis,
            knowledgePoints = knowledgePoints,
            subject = subject,
            difficulty = difficulty,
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
        const val EXTRA_QUESTION_ID = "extra_question_id"
    }
}
