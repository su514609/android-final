package com.cuotiben.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "question")
data class Question(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "imagePath")
    val imagePath: String = "",
    @ColumnInfo(name = "ocrText")
    val ocrText: String = "",
    @ColumnInfo(name = "questionType")
    val questionType: String = TYPE_CHOICE,
    @ColumnInfo(name = "answer")
    val answer: String = "",
    @ColumnInfo(name = "analysis")
    val analysis: String = "",
    @ColumnInfo(name = "knowledgePoints")
    val knowledgePoints: String = "",
    @ColumnInfo(name = "subject")
    val subject: String = "",
    @ColumnInfo(name = "difficulty")
    val difficulty: Int = 3,
    @ColumnInfo(name = "easeFactor")
    val easeFactor: Float = 2.5f,
    @ColumnInfo(name = "interval")
    val interval: Int = 0,
    @ColumnInfo(name = "repetitions")
    val repetitions: Int = 0,
    @ColumnInfo(name = "dueDate")
    val dueDate: Long = 0,
    @ColumnInfo(name = "status")
    val status: String = STATUS_NEW,
    @ColumnInfo(name = "createdAt")
    val createdAt: Long = 0,
    @ColumnInfo(name = "lastReviewedAt")
    val lastReviewedAt: Long = 0
) {
    companion object {
        const val STATUS_NEW = "新题"
        const val STATUS_LEARNING = "学习中"
        const val STATUS_MASTERED = "已掌握"

        const val TYPE_CHOICE = "选择题"
        const val TYPE_JUDGE = "判断题"
        const val TYPE_SHORT_ANSWER = "简答题"
        val TYPES = listOf(TYPE_CHOICE, TYPE_JUDGE, TYPE_SHORT_ANSWER)

        /** 题型不在枚举内时回退为选择题 */
        fun normalizeType(raw: String?): String =
            raw?.trim()?.takeIf { it in TYPES } ?: TYPE_CHOICE
    }
}
