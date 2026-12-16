package com.cuotiben.app.data

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Sm2SchedulerTest {

    private val reviewedAt = 1_000_000_000_000L
    private val dayMillis = 24L * 60 * 60 * 1000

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

    @Test
    fun `连续答对时复习间隔为 1、6、17 天`() {
        var q = Question()

        q = Sm2Scheduler.update(q, Sm2Scheduler.RATING_EASY, reviewedAt)
        assertEquals(1, q.repetitions)
        assertEquals(1, q.interval)
        assertEquals(startOfDay(reviewedAt) + 1 * dayMillis, q.dueDate)

        q = Sm2Scheduler.update(q, Sm2Scheduler.RATING_EASY, reviewedAt)
        assertEquals(2, q.repetitions)
        assertEquals(6, q.interval)

        q = Sm2Scheduler.update(q, Sm2Scheduler.RATING_EASY, reviewedAt)
        assertEquals(3, q.repetitions)
        assertEquals(17, q.interval)
    }

    @Test
    fun `答错后间隔重置为 1 天且连续答对次数清零`() {
        var q = Question(repetitions = 3, interval = 16, easeFactor = 2.7f)

        q = Sm2Scheduler.update(q, Sm2Scheduler.RATING_AGAIN, reviewedAt)

        assertEquals(0, q.repetitions)
        assertEquals(1, q.interval)
        assertEquals(startOfDay(reviewedAt) + dayMillis, q.dueDate)
        assertEquals(Question.STATUS_LEARNING, q.status)
    }

    @Test
    fun `晚间复习的到期日归一化到当天 0 点`() {
        val evening = startOfDay(reviewedAt) + 22L * 60 * 60 * 1000 + 45L * 60 * 1000
        val q = Question()

        val result = Sm2Scheduler.update(q, Sm2Scheduler.RATING_AGAIN, evening)

        assertEquals(startOfDay(evening) + dayMillis, result.dueDate)
    }

    @Test
    fun `模糊评分使难度因子降低约 0点14`() {
        val q = Question(easeFactor = 2.5f)

        val result = Sm2Scheduler.update(q, Sm2Scheduler.RATING_FUZZY, reviewedAt)

        assertEquals(2.36f, result.easeFactor, 0.001f)
    }

    @Test
    fun `难度因子不会低于下限 1点3`() {
        val q = Question(easeFactor = 1.3f, repetitions = 5, interval = 10)

        val result = Sm2Scheduler.update(q, Sm2Scheduler.RATING_FUZZY, reviewedAt)

        assertEquals(Sm2Scheduler.MIN_EASE_FACTOR, result.easeFactor, 0.001f)
    }

    @Test
    fun `复习间隔达到 21 天时标记为已掌握`() {
        val q = Question(interval = 8, easeFactor = 2.5f, repetitions = 2)

        val result = Sm2Scheduler.update(q, Sm2Scheduler.RATING_EASY, reviewedAt)

        assertEquals(21, result.interval)
        assertEquals(Question.STATUS_MASTERED, result.status)
    }

    @Test
    fun `间隔未达到 21 天时保持学习中状态`() {
        val q = Question()

        val result = Sm2Scheduler.update(q, Sm2Scheduler.RATING_EASY, reviewedAt)

        assertEquals(Question.STATUS_LEARNING, result.status)
    }

    @Test
    fun `非法自评值抛出异常`() {
        val q = Question()

        assertThrows(IllegalArgumentException::class.java) {
            Sm2Scheduler.update(q, 2, reviewedAt)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Sm2Scheduler.update(q, 6, reviewedAt)
        }
    }
}
