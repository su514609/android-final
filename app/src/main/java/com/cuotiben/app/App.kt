package com.cuotiben.app

import android.app.Application
import androidx.room.Room
import com.cuotiben.app.ai.AiConfig
import com.cuotiben.app.ai.AiService
import com.cuotiben.app.data.AppDatabase
import com.cuotiben.app.data.QuestionRepository
import com.cuotiben.app.data.QuestionRepositoryImpl
import com.cuotiben.app.data.SettingsRepository
import com.cuotiben.app.ocr.OcrRecognizer
import com.cuotiben.app.review.ReminderScheduler

class App : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var questionRepository: QuestionRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var ocrRecognizer: OcrRecognizer
        private set
    lateinit var aiService: AiService
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(this, AppDatabase::class.java, "cuotiben.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .build()
        questionRepository = QuestionRepositoryImpl(database)
        settingsRepository = SettingsRepository(this)
        ocrRecognizer = OcrRecognizer()
        aiService = AiService(object : AiConfig {
            override val apiKey get() = settingsRepository.apiKey
            override val provider get() = settingsRepository.provider
        })
        if (settingsRepository.reminderEnabled) {
            ReminderScheduler.schedule(this, settingsRepository, replace = false)
        }
    }
}
