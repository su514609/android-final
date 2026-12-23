package com.cuotiben.app.review

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cuotiben.app.R

/** 复习提醒通知：渠道创建 + 到期提醒 */
object Notifier {

    private const val CHANNEL_ID = "review_reminder"
    private const val NOTIFICATION_ID = 1001

    // 用组件名构造跳转 Intent，避免 review 包反向依赖 ui 包（依赖方向约束）
    private const val REVIEW_ACTIVITY_CLASS = "com.cuotiben.app.ui.review.ReviewActivity"

    private fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notify_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notify_channel_desc)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun showReviewReminder(context: Context, dueCount: Int) {
        if (!hasNotificationPermission(context)) {
            return
        }
        createChannel(context)
        val intent = Intent().setClassName(context, REVIEW_ACTIVITY_CLASS)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notify_title))
            .setContentText(context.getString(R.string.notify_content, dueCount))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    /**
     * 设置页"发送测试通知"用：立即验证渠道与权限链路。
     * 返回是否实际发出通知：无通知权限或系统拒绝时不发并返回 false，由调用方提示用户。
     */
    fun showTestNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        createChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notify_title))
            .setContentText(context.getString(R.string.notify_test_content))
            .setAutoCancel(true)
            .build()
        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }
}
