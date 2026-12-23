package com.cuotiben.app.ui.confirm

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.signature.ObjectKey
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.ai.AiAnalysis
import com.cuotiben.app.ai.AiResult
import com.cuotiben.app.ai.FailureReason
import com.cuotiben.app.data.Question
import com.cuotiben.app.databinding.ActivityOcrConfirmBinding
import com.cuotiben.app.ocr.ImageStorage
import com.cuotiben.app.ocr.OcrPreprocessor
import com.cuotiben.app.review.DateUtils
import com.cuotiben.app.ui.MainActivity
import com.cuotiben.app.ui.addSystemBarsPadding
import com.cuotiben.app.ui.detail.QuestionDetailActivity
import com.cuotiben.app.ui.fallback.ManualFallbackActivity
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * OCR 确认页：识别文字可编辑 → 确认入库 → AI 解析 → 结果确认保存；
 * AI 失败可重试或进入手动填写兜底页。
 */
class OcrConfirmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOcrConfirmBinding
    private lateinit var imagePath: String

    /** 识别 / 旋转 / 裁剪 / AI 解析进行中标记：期间禁用按钮，避免重入与图片读写竞争 */
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOcrConfirmBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.addSystemBarsPadding()

        imagePath = intent.getStringExtra(EXTRA_IMAGE_PATH).orEmpty()
        if (imagePath.isNotBlank() && File(imagePath).exists()) {
            Glide.with(this).load(File(imagePath)).into(binding.ivQuestionImage)
        } else {
            binding.ivQuestionImage.setImageResource(R.drawable.ic_image)
        }

        binding.btnReRecognize.setOnClickListener { runRecognition() }
        binding.btnRotate.setOnClickListener { rotateImage() }
        binding.btnCropApply.setOnClickListener { applyCropAndRecognize() }
        binding.cropOverlay.onCropChanged = { rect ->
            binding.btnCropApply.isEnabled = !busy && rect != null
        }
        binding.btnConfirmSave.setOnClickListener {
            if (busy) return@setOnClickListener
            val text = binding.etOcrText.text?.toString()?.trim().orEmpty()
            if (text.isBlank()) {
                Toast.makeText(this, R.string.ocr_text_required, Toast.LENGTH_SHORT).show()
            } else {
                analyze(text)
            }
        }
        runRecognition()
    }

    /** 切换忙碌状态：统一控制进度提示与各操作按钮可用性 */
    private fun setBusy(value: Boolean) {
        busy = value
        binding.progressLayout.visibility = if (value) View.VISIBLE else View.GONE
        binding.btnReRecognize.isEnabled = !value
        binding.btnRotate.isEnabled = !value
        binding.btnConfirmSave.isEnabled = !value
        binding.btnCropApply.isEnabled = !value && binding.cropOverlay.cropRect != null
    }

    private fun runRecognition() {
        if (busy) return
        val app = application as App
        binding.tvProgressText.setText(R.string.ocr_recognizing)
        setBusy(true)
        lifecycleScope.launch {
            val text = try {
                app.ocrRecognizer.recognize(imagePath)
            } catch (e: Exception) {
                Log.w(TAG, "OCR 识别失败", e)
                ""
            }
            if (isFinishing || isDestroyed) return@launch
            setBusy(false)
            if (text.isBlank()) {
                Toast.makeText(this@OcrConfirmActivity, R.string.ocr_failed, Toast.LENGTH_SHORT).show()
            } else {
                binding.etOcrText.setText(text)
            }
        }
    }

    /** 顺时针旋转 90° 并重新识别，用于拍照方向不对时纠偏 */
    private fun rotateImage() {
        if (busy) return
        setBusy(true)
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val upright = OcrPreprocessor.decodeUpright(imagePath) ?: return@withContext false
                val rotated = Bitmap.createBitmap(
                    upright, 0, 0, upright.width, upright.height,
                    Matrix().apply { postRotate(90f) }, true
                )
                upright.recycle()
                val ok = runCatching { ImageStorage.saveBitmap(File(imagePath), rotated) }.isSuccess
                rotated.recycle()
                ok
            }
            if (isFinishing || isDestroyed) return@launch
            if (!saved) {
                setBusy(false)
                Toast.makeText(this@OcrConfirmActivity, R.string.ocr_rotate_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            binding.cropOverlay.reset()
            reloadImage()
            setBusy(false)
            runRecognition()
        }
    }

    /** 把裁剪框选区从原图裁出、覆盖原图并重新识别 */
    private fun applyCropAndRecognize() {
        if (busy) return
        val rect = binding.cropOverlay.cropRect ?: return
        val iv = binding.ivQuestionImage
        if (iv.width <= 0 || iv.height <= 0) return
        setBusy(true)
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val upright = OcrPreprocessor.decodeUpright(imagePath) ?: return@withContext false
                val scale = minOf(iv.width.toFloat() / upright.width, iv.height.toFloat() / upright.height)
                val offX = (iv.width - upright.width * scale) / 2f
                val offY = (iv.height - upright.height * scale) / 2f
                val left = ((rect.left - offX) / scale).roundToInt().coerceIn(0, upright.width - 1)
                val top = ((rect.top - offY) / scale).roundToInt().coerceIn(0, upright.height - 1)
                val right = ((rect.right - offX) / scale).roundToInt().coerceIn(left + 1, upright.width)
                val bottom = ((rect.bottom - offY) / scale).roundToInt().coerceIn(top + 1, upright.height)
                val cropped = runCatching {
                    Bitmap.createBitmap(upright, left, top, right - left, bottom - top)
                }.getOrNull()
                upright.recycle()
                val ok = cropped != null &&
                    runCatching { ImageStorage.saveBitmap(File(imagePath), cropped) }.isSuccess
                cropped?.recycle()
                ok
            }
            if (isFinishing || isDestroyed) return@launch
            if (!saved) {
                setBusy(false)
                Toast.makeText(this@OcrConfirmActivity, R.string.ocr_crop_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            binding.cropOverlay.reset()
            reloadImage()
            setBusy(false)
            runRecognition()
        }
    }

    private fun reloadImage() {
        Glide.with(this)
            .load(File(imagePath))
            .signature(ObjectKey(System.currentTimeMillis()))
            .into(binding.ivQuestionImage)
    }

    private fun analyze(ocrText: String) {
        if (busy) return
        val app = application as App
        binding.tvProgressText.setText(R.string.ai_analyzing)
        setBusy(true)

        lifecycleScope.launch {
            val result = app.aiService.analyze(ocrText)
            if (isFinishing || isDestroyed) return@launch
            setBusy(false)

            when (result) {
                is AiResult.Success -> showResultDialog(result.data)
                is AiResult.Failure -> showFailureDialog(result.reason, ocrText)
            }
        }
    }

    private fun showResultDialog(analysis: AiAnalysis) {
        val message = getString(
            R.string.ai_result_content,
            analysis.questionType,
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
            questionType = analysis.questionType,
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
        private const val TAG = "OcrConfirmActivity"
    }
}
