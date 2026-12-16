package com.cuotiben.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "review_log",
    indices = [Index(value = ["questionId"])]
)
data class ReviewLog(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "questionId")
    val questionId: Long,
    @ColumnInfo(name = "reviewDate")
    val reviewDate: Long,
    @ColumnInfo(name = "rating")
    val rating: Int
)
