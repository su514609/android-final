package com.cuotiben.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 知识点表：错题与知识点多对多（question_kp），支持知识点级统计与按知识点复习 */
@Entity(
    tableName = "knowledge_point",
    indices = [Index(value = ["name"], unique = true)]
)
data class KnowledgePoint(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "name")
    val name: String
)
