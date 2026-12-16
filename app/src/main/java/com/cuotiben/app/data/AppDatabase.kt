package com.cuotiben.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Question::class, ReviewLog::class, Subject::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun reviewLogDao(): ReviewLogDao
    abstract fun subjectDao(): SubjectDao
}
