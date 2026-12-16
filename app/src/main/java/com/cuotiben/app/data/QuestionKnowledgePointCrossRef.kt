package com.cuotiben.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "question_kp",
    primaryKeys = ["questionId", "kpId"],
    foreignKeys = [
        ForeignKey(
            entity = Question::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = KnowledgePoint::class,
            parentColumns = ["id"],
            childColumns = ["kpId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("kpId")]
)
data class QuestionKnowledgePointCrossRef(
    val questionId: Long,
    val kpId: Long
)
