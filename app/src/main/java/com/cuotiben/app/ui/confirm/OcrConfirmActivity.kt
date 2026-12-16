package com.cuotiben.app.ui.confirm

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.ai.AiAnalysis
import com.cuotiben.app.ai.AiResult
import com.cuotiben.app.ai.FailureReason
import com.cuotiben.app.data.Question
import com.cuotiben.app.databinding.ActivityOcrConfirmBinding
import com.cuotiben.app.review.DateUtils
import com.cuotiben.app.ui.MainActivity
import com.cuotiben.app.ui.detail.QuestionDetailActivity
import com.cuotiben.app.ui.fallback.ManualFallbackActivity
import java.io.File
import kotlinx.coroutines.launch

/**
 * OCR 确认页：识别文字可编辑 → 确认入库 → AI 解析 → 结果确认保存；
 * AI 失败可重试或进入手动填写兜底页。
 */
class OcrConfirmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOcrConfirmBinding
    private lateinit var imagePath: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOcrConfirmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        imagePath = intent.getStringExtra(EXTRA_IMAGE_PATH).orEmpty()
        if (imagePath.isNotBlank() && File(imagePath).exists()) {
            Glide.with(this).load(File(imagePath)).into(binding.ivQuestionImage)
        } else {
            binding.ivQuestionImage.setImageResource(R.drawable.ic_image)
        }

        binding.btnReRecognize.setOnClickListener { runRecognition() }
        binding.btnConfirmSave.setOnClickListener {
            val text = binding.etOcrText.text?.toString()?.trim().orEmpty()
            if (text.isBlank()) {
                Toast.makeText(this, R.string.ocr_text_required, Toast.LENGTH_SHORT).show()
            } else {
                analyze(text)
            }
        }
        runRecognition()
    }

    private fun runRecognition() {
        val app = application as App
        binding.progressLayout.visibility = android.view.View.VISIBLE
        lifecycleScope.launch {
            val text = try {
                app.ocrRecognizer.recognize(imagePath)
            } catch (e: Exception) {
                ""
            }
            binding.progressLayout.visibility = android.view.View.GONE
            if (text.isBlank()) {
                Toast.makeText(this@OcrConfirmActivity, R.string.ocr_failed, Toast.LENGTH_SHORT).show()
            } else {
                binding.etOcrText.setText(text)
            }
        }
    }

    private fun analyze(ocrText: String) {
        val app = application as App
        binding.tvProgressText.setText(R.string.ai_analyzing)
        binding.progressLayout.visibility = android.view.View.VISIBLE
        binding.btnConfirmSave.isEnabled = false
        binding.btnReRecognize.isEnabled = false

        lifecycleScope.launch {
            val result = app.aiService.analyze(ocrText)
            binding.progressLayout.visibility = android.view.View.GONE
            binding.btnConfirmSave.isEnabled = true
            binding.btnReRecognize.isEnabled = true

            when (result) {
                is AiResult.Success -> showResultDialog(result.analysis)
                is AiResult.Failure -> showFailureDialog(result.reason, ocrText)
            }
        }
    }

    private fun showResultDialog(analysis: AiAnalysis) {
        val message = getString(
            R.string.ai_result_content,
            analysis.subject,
            analysis.knowledgePoints.joinToString("、"),
            analysis.difficulty,
            analysis.answer,
            analysis.analysis
        )
        val app = application as App
        lifecycleScope.launch {
            val defaultSubject = getString(R.string.subject_default)
            val aiSubject = analysis.subject.ifBlank { defaultSubject }
            val newEntryLabel = getString(R.string.ai_subject_new, aiSubject)

            val subjects = app.questionRepository.allSubjects().map { it.name }.toMutableList()
            if (subjects.none { it == aiSubject }) {
                subjects.add(if (subjects.isEmpty() && aiSubject == defaultSubject) defaultSubject else newEntryLabel)
            }
            if (subjects.isEmpty()) subjects.add(defaultSubject)

            val picker = layoutInflater.inflate(R.layout.dialog_subject_picker, null)
            val spinner = picker.findViewById<Spinner>(R.id.sp_subject)
            spinner.adapter = ArrayAdapter(
                this@OcrConfirmActivity, android.R.layout.simple_spinner_item, subjects
            ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            spinner.setSelection(
                subjects.indexOfFirst { it == aiSubject || it == newEntryLabel }.coerceAtLeast(0)
            )

            AlertDialog.Builder(this@OcrConfirmActivity)
                .setTitle(R.string.ai_result_title)
                .setMessage(message)
                .setView(picker)
                .setPositiveButton(R.string.ai_result_save) { _, _ ->
                    val chosen = subjects[spinner.selectedItemPosition]
                    saveAndGo(analysis, if (chosen == newEntryLabel) aiSubject else chosen)
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private fun showFailureDialog(reason: FailureReason, ocrText: String) {
        val messageId = when (reason) {
            FailureReason.NO_API_KEY -> R.string.api_key_missing
            FailureReason.API_ERROR -> R.string.ai_fail_api_error
            FailureReason.NETWORK_OR_PARSE -> R.string.ai_fail_network
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.ai_failed_title)
            .setMessage(messageId)
            .setPositiveButton(
                if (reason == FailureReason.NO_API_KEY) R.string.ai_go_settings else R.string.retry
            ) { _, _ ->
                if (reason == FailureReason.NO_API_KEY) {
                    startActivity(
                        Intent(this, MainActivity::class.java)
                            .putExtra(MainActivity.EXTRA_NAV_TAB, R.id.nav_settings)
                    )
                    finish()
                } else {
                    analyze(ocrText)
                }
            }
            .setNeutralButton(R.string.manual_fill) { _, _ ->
                startActivity(
                    Intent(this, ManualFallbackActivity::class.java)
                        .putExtra(ManualFallbackActivity.EXTRA_IMAGE_PATH, imagePath)
                        .putExtra(ManualFallbackActivity.EXTRA_OCR_TEXT, ocrText)
                )
                finish()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun saveAndGo(analysis: AiAnalysis, subject: String = analysis.subject) {
        val app = application as App
        val now = System.currentTimeMillis()
        val question = Question(
            imagePath = imagePath,
            ocrText = binding.etOcrText.text?.toString()?.trim().orEmpty(),
            answer = analysis.answer,
            analysis = analysis.analysis,
            knowledgePoints = analysis.knowledgePoints.joinToString(","),
            subject = subject,
            difficulty = analysis.difficulty,
            dueDate = DateUtils.startOfToday(),
            createdAt = now
        )
        lifecycleScope.launch {
            val id = app.questionRepository.insert(question)
            startActivity(
                Intent(this@OcrConfirmActivity, QuestionDetailActivity::class.java)
                    .putExtra(QuestionDetailActivity.EXTRA_QUESTION_ID, id)
            )
            finish()
        }
    }

    companion object {
        const val EXTRA_IMAGE_PATH = "extra_image_path"
    }
}
