package com.cuotiben.app.ocr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Log

/**
 * OCR 前图像预处理：按 EXIF 摆正方向、限制最长边、灰度化 + 对比度拉伸。
 * 屏幕/纸张拍照常见摩尔纹、反光与低对比度，拉伸对比度后中文识别率明显提升。
 */
object OcrPreprocessor {

    private const val TAG = "OcrPreprocessor"

    /** 最长边上限：超过则按 2 的幂降采样（缓解摩尔纹、控制内存） */
    private const val MAX_LONG_SIDE = 1600

    /** 对比度范围低于该值时不做拉伸，避免放大噪声 */
    private const val MIN_CONTRAST_RANGE = 40

    fun decodeAndPreprocess(path: String): Bitmap? {
        val options = BitmapFactory.Options().apply { inSampleSize = computeSampleSize(path) }
        var decoded = BitmapFactory.decodeFile(path, options) ?: return null
        decoded = rotateByExif(decoded, path)
        return enhanceContrast(decoded)
    }

    /** 解码并按 EXIF 摆正（不做对比度拉伸），供裁剪等显示一致的场景使用 */
    fun decodeUpright(path: String): Bitmap? {
        val options = BitmapFactory.Options().apply { inSampleSize = computeSampleSize(path) }
        val decoded = BitmapFactory.decodeFile(path, options) ?: return null
        return rotateByExif(decoded, path)
    }

    private fun computeSampleSize(path: String): Int {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return 1

        var sampleSize = 1
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (longSide / (sampleSize * 2) >= MAX_LONG_SIDE) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun rotateByExif(src: Bitmap, path: String): Bitmap {
        val orientation = try {
            ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (e: Exception) {
            Log.w(TAG, "读取 EXIF 失败，按无旋转处理", e)
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return src
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, Matrix().apply {
            postRotate(degrees)
        }, true)
        src.recycle()
        return rotated
    }

    private fun enhanceContrast(src: Bitmap): Bitmap {
        val width = src.width
        val height = src.height
        val pixels = IntArray(width * height)
        src.getPixels(pixels, 0, width, 0, 0, width, height)

        var minL = 255
        var maxL = 0
        for (p in pixels) {
            val l = luminance(p)
            if (l < minL) minL = l
            if (l > maxL) maxL = l
        }
        val range = maxL - minL
        if (range < MIN_CONTRAST_RANGE) return src

        val lut = IntArray(256) { ((it - minL) * 255f / range).toInt().coerceIn(0, 255) }
        for (i in pixels.indices) {
            val p = pixels[i]
            val l = lut[luminance(p)]
            pixels[i] = (p and 0xFF000000.toInt()) or (l shl 16) or (l shl 8) or l
        }
        src.recycle()
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun luminance(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (299 * r + 587 * g + 114 * b) / 1000
    }
}
