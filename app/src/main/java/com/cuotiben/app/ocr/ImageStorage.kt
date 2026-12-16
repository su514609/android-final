package com.cuotiben.app.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** 错题图片文件管理：统一存放于应用内部目录，命名 q_<时间戳>.jpg */
object ImageStorage {

    fun imagesDir(context: Context): File =
        File(context.filesDir, "images").apply { mkdirs() }

    fun newImageFile(context: Context): File =
        File(imagesDir(context), "q_${System.currentTimeMillis()}.jpg")

    /** 将外部 Uri（相册选图）复制到应用内部目录，返回存储路径 */
    suspend fun saveUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val dest = newImageFile(context)
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "无法读取图片" }
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        dest.absolutePath
    }

    fun delete(path: String) {
        if (path.isNotBlank()) {
            runCatching { File(path).delete() }
        }
    }

    /** 把处理后的位图写回指定文件（旋转/裁剪后覆盖原图） */
    fun saveBitmap(file: File, bitmap: Bitmap) {
        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
        }
    }
}
