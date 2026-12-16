package com.cuotiben.app.ui.confirm

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.ai.AiAnalysis
import com.cuotiben.app.ai.AiResult
import com.cuotiben.app.data.Question
import com.cuotiben.app.databinding.ActivityOcrConfirmBinding
import com.cuotiben.app.review.DateUtils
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
        Glide.with(this).load(File(imagePath)).into(binding.ivQuestionImage)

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
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.tvProgressText.visibility = android.view.View.VISIBLE
        lifecycleScope.launch {
            val text = try {
                app.ocrRecognizer.recognize(imagePath)
            } catch (e: Exception) {
                ""
            }
            binding.progressBar.visibility = android.view.View.GONE
            binding.tvProgressText.visibility = android.view.View.GONE
            if (text.isBlank()) {
                Toast.makeText(this@OcrConfirmActivity, R.string.ocr_failed, Toast.LENGTH_SHORT).show()
            } else {
                binding.etOcrText.setText(text)
            }
        }
    }

    private fun analyze(ocrText: String) {
        val app = application as App
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.tvProgressText.setText(R.string.ai_analyzing)
        binding.tvProgressText.visibility = android.view.View.VISIBLE
        binding.btnConfirmSave.isEnabled = false
        binding.btnReRecognize.isEnabled = false

        lifecycleScope.launch {
            val result = app.aiService.analyze(ocrText)
            binding.progressBar.visibility = android.view.View.GONE
            binding.tvProgressText.visibility = android.view.View.GONE
            binding.btnConfirmSave.isEnabled = true
            binding.btnReRecognize.isEnabled = true

            when (result) {
                is AiResult.Success -> showResultDialog(result.analysis)
                is AiResult.Failure -> showFailureDialog(result.message, ocrText)
            }
        }
    }

    private fun showResultDialog(analysis: AiAnalysis) {
        val message = buildString {
            appendLine("科目：${analysis.subject}")
            appendLine("知识点：${analysis.knowledgePoints.joinToString("、")}")
            appendLine("难度：${analysis.difficulty} / 5")
            appendLine()
            appendLine("答案：${analysis.answer}")
            appendLine()
            appendLine("解析：${analysis.analysis}")
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.ai_result_title)
            .setMessage(message)
            .setPositiveButton(R.string.ai_result_save) { _, _ -> saveAndGo(analysis) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showFailureDialog(message: String, ocrText: String) {
        AlertDialog.Builder(this)
            .setTitle(R.string.ai_failed_title)
            .setMessage(message)
            .setPositiveButton(R.string.retry) { _, _ -> analyze(ocrText) }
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

    private fun saveAndGo(analysis: AiAnalysis) {
        val app = application as App
        val now = System.currentTimeMillis()
        val question = Question(
            imagePath = imagePath,
            ocrText = binding.etOcrText.text?.toString()?.trim().orEmpty(),
            answer = analysis.answer,
            analysis = analysis.analysis,
            knowledgePoints = analysis.knowledgePoints.joinToString(","),
            subject = analysis.subject,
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
