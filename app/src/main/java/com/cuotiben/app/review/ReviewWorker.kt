package com.cuotiben.app.review

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cuotiben.app.App

/** 每日检查到期错题，数量大于 0 时发送本地通知 */
class ReviewWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as App
        val dueCount = app.questionRepository.dueCount(DateUtils.startOfToday())
        if (dueCount > 0) {
            Notifier.showReviewReminder(applicationContext, dueCount)
        }
        return Result.success()
    }
}
