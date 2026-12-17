package com.cuotiben.app.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.cuotiben.app.data.Question
import com.cuotiben.app.data.QuestionRepository
import com.cuotiben.app.review.DateUtils
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.InstanceCreator
import com.google.gson.reflect.TypeToken
import java.io.File

/** 导出与分享：纯文本 / JSON 备份，支持从 JSON 恢复 */
object ExportService {

    private const val EXPORT_DIR = "exports"
    private const val TEXT_FILE = "错题本导出.txt"
    private const val JSON_FILE = "错题本备份.json"
    private const val FILE_PROVIDER_SUFFIX = ".fileprovider"

    data class BackupData(val version: Int, val questions: List<Question>)

    suspend fun exportText(context: Context, repository: QuestionRepository): File? {
        val questions = repository.getAll()
        if (questions.isEmpty()) return null
        val text = buildString {
            questions.forEach { q ->
                appendLine("【科目】${q.subject}（${q.questionType}）")
                appendLine("【题干】${q.ocrText}")
                appendLine("【知识点】${q.knowledgePoints}")
                appendLine("【难度】${q.difficulty} / 5")
                appendLine("【答案】${q.answer}")
                appendLine("【解析】${q.analysis}")
                appendLine("【下次复习】${DateUtils.formatDate(q.dueDate)}")
                appendLine("----------------------------------------")
            }
        }
        return writeExportFile(context, TEXT_FILE, text)
    }

    suspend fun exportJson(context: Context, repository: QuestionRepository): File? {
        val questions = repository.getAll()
        if (questions.isEmpty()) return null
        val json = Gson().toJson(BackupData(version = 1, questions = questions))
        return writeExportFile(context, JSON_FILE, json)
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + FILE_PROVIDER_SUFFIX, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    /** 解析备份 JSON（兼容 BackupData 包裹格式与旧版裸数组格式），解析失败返回 null */
    fun parseBackup(content: String): List<Question>? {
        // 旧备份缺少新增字段（如题型）时，用默认构造值补齐而不是留 null
        val gson = GsonBuilder()
            .registerTypeAdapter(Question::class.java, InstanceCreator<Question> { Question() })
            .create()
        return runCatching { gson.fromJson(content, BackupData::class.java) }
            .getOrNull()?.questions
            ?: runCatching {
                gson.fromJson<List<Question>>(content, object : TypeToken<List<Question>>() {}.type)
            }.getOrNull()
    }

    /**
     * 去重：与已有错题（及同批次内）科目+题干完全一致的条目被剔除；
     * 题干为空的条目无法可靠判重，原样保留。
     */
    fun dedupeNew(existing: List<Question>, incoming: List<Question>): List<Question> {
        val seen = existing.mapTo(mutableSetOf()) { it.subject to it.ocrText.trim() }
        val result = mutableListOf<Question>()
        incoming.forEach { q ->
            val key = q.subject to q.ocrText.trim()
            if (key.second.isBlank() || seen.add(key)) result.add(q)
        }
        return result
    }

    /** 解析备份 JSON 并去重插入，返回新增数量；解析失败返回 -1 */
    suspend fun restoreFromJson(repository: QuestionRepository, content: String): Int {
        val questions = parseBackup(content) ?: return -1
        val toInsert = dedupeNew(repository.getAll(), questions)
        toInsert.forEach { q -> repository.insert(q.copy(id = 0)) }
        return toInsert.size
    }

    private fun writeExportFile(context: Context, fileName: String, content: String): File? {
        val dir = File(context.cacheDir, EXPORT_DIR)
        if (!dir.exists() && !dir.mkdirs()) return null
        val file = File(dir, fileName)
        return try {
            file.writeText(content)
            file
        } catch (e: Exception) {
            null
        }
    }
}
