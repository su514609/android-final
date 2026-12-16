package com.cuotiben.app.data

import java.util.Calendar
import kotlin.math.round

/**
 * 简化版 SM-2 间隔重复算法（纯 Kotlin，可在 JVM 单元测试中运行）。
 *
 * 规则（自评：1=不会 3=模糊 5=会）：
 * - rating < 3：连续答对次数清零，间隔重置为 1 天；
 * - 否则：更新难度因子（下限 1.3），连续答对次数 +1，
 *   间隔依次为 1 天 → 6 天 → round(旧间隔 × 新难度因子)；
 * - 复习间隔达到 21 天判定为"已掌握"；
 * - 到期日统一归一化到复习当天 0 点 + 间隔天数，保证晚间复习的题目
 *   也能落在次日每日提醒的检查窗口内。
 */
object Sm2Scheduler {

    const val RATING_AGAIN = 1
    const val RATING_FUZZY = 3
    const val RATING_EASY = 5

    const val DEFAULT_EASE_FACTOR = 2.5f
    const val MIN_EASE_FACTOR = 1.3f
    const val MASTERED_INTERVAL_DAYS = 21

    private const val DAY_MILLIS = 24L * 60 * 60 * 1000

    fun update(q: Question, rating: Int, reviewedAt: Long): Question {
        require(rating == RATING_AGAIN || rating == RATING_FUZZY || rating == RATING_EASY) {
            "rating 必须为 1、3、5，实际为 $rating"
        }
        val baseDay = startOfDay(reviewedAt)
        return if (rating < 3) {
            q.copy(
                repetitions = 0,
                interval = 1,
                easeFactor = maxOf(MIN_EASE_FACTOR, q.easeFactor),
                dueDate = baseDay + DAY_MILLIS,
                lastReviewedAt = reviewedAt,
                status = Question.STATUS_LEARNING
            )
        } else {
            val newEaseFactor = maxOf(
                MIN_EASE_FACTOR,
                q.easeFactor + (0.1f - (5 - rating) * (0.08f + (5 - rating) * 0.02f))
            )
            val repetitions = q.repetitions + 1
            val interval = when (repetitions) {
                1 -> 1
                2 -> 6
                else -> maxOf(1, round(q.interval * newEaseFactor).toInt())
            }
            q.copy(
                repetitions = repetitions,
                interval = interval,
                easeFactor = newEaseFactor,
                dueDate = baseDay + interval * DAY_MILLIS,
                lastReviewedAt = reviewedAt,
                status = if (interval >= MASTERED_INTERVAL_DAYS) {
                    Question.STATUS_MASTERED
                } else {
                    Question.STATUS_LEARNING
                }
            )
        }
    }

    private fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
