package com.cuotiben.app.review

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.cuotiben.app.data.SettingsRepository
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** 每日复习提醒调度：按用户设定时间周期性执行 ReviewWorker */
object ReminderScheduler {

    const val WORK_NAME = "daily_review_reminder"

    fun schedule(context: Context, settings: SettingsRepository, replace: Boolean) {
        val request = PeriodicWorkRequestBuilder<ReviewWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(computeInitialDelay(settings.reminderHour, settings.reminderMinute), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            if (replace) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private fun computeInitialDelay(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis - now.timeInMillis
    }
}
