package com.cuotiben.app.ocr

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * ML Kit 中文端侧 OCR。
 * 对外只暴露冻结接口：suspend fun recognize(imagePath: String): String
 * 识别前先做预处理（摆正方向、降采样、对比度拉伸），图片损坏时返回空串。
 */
class OcrRecognizer {

    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }

    suspend fun recognize(imagePath: String): String = withContext(Dispatchers.Default) {
        val bitmap = OcrPreprocessor.decodeAndPreprocess(imagePath) ?: return@withContext ""
        suspendCancellableCoroutine { cont ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { result ->
                    bitmap.recycle()
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener { e ->
                    bitmap.recycle()
                    if (cont.isActive) cont.resumeWithException(e)
                }
        }
    }
}
