package com.cuotiben.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** DAO / Repository 增删改查仪器测试（内存数据库，覆盖开发规约第 11 节要求） */
@RunWith(AndroidJUnit4::class)
class QuestionDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: QuestionRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = QuestionRepositoryImpl(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun sample(subject: String = "数学", dueDate: Long = 0L) = Question(
        imagePath = "/images/q_test.jpg",
        ocrText = "计算 1 + 1",
        answer = "2",
        analysis = "加法",
        knowledgePoints = "加法,基础",
        subject = subject,
        dueDate = dueDate
    )

    @Test
    fun `插入错题后可查询且科目自动入库`() = runBlocking {
        val id = repository.insert(sample())
        assertTrue(id > 0)

        val q = requireNotNull(repository.getById(id))
        assertEquals("计算 1 + 1", q.ocrText)
        assertEquals(Question.STATUS_NEW, q.status)
        assertEquals(2.5f, q.easeFactor)
        assertTrue(repository.allSubjects().any { it.name == "数学" })
    }

    @Test
    fun `到期题目过滤未到期并按到期时间升序排列`() = runBlocking {
        val today = 1_000_000L
        repository.insert(sample(dueDate = today + 1000))
        repository.insert(sample(dueDate = today - 2000))
        repository.insert(sample(dueDate = today - 9000))

        val due = repository.getDueQuestions(today)
        assertEquals(2, due.size)
        assertEquals(today - 9000, due[0].dueDate)
        assertEquals(today - 2000, due[1].dueDate)
        assertEquals(2, repository.dueCount(today))
    }

    @Test
    fun `自评会更新复习计划并写入复习记录`() = runBlocking {
        val now = System.currentTimeMillis()
        val id = repository.insert(sample(dueDate = now))
        val q = requireNotNull(repository.getById(id))

        val updated = repository.updateReview(q, Sm2Scheduler.RATING_EASY)
        assertEquals(1, updated.repetitions)
        assertEquals(6, updated.interval)
        assertTrue(updated.dueDate > now)
        assertEquals(Question.STATUS_LEARNING, updated.status)

        val persisted = requireNotNull(repository.getById(id))
        assertEquals(updated.interval, persisted.interval)
        val logs = repository.reviewLogsSince(now - 1000)
        assertEquals(1, logs.size)
        assertEquals(id, logs[0].questionId)
        assertEquals(Sm2Scheduler.RATING_EASY, logs[0].rating)
    }

    @Test
    fun `删除错题级联删除复习记录`() = runBlocking {
        val id = repository.insert(sample())
        val q = requireNotNull(repository.getById(id))
        repository.updateReview(q, Sm2Scheduler.RATING_AGAIN)
        assertEquals(1, repository.reviewLogsSince(0).size)

        repository.delete(q)
        assertNull(repository.getById(id))
        assertEquals(0, repository.reviewLogsSince(0).size)
    }

    @Test
    fun `科目可增删且重名添加被拒绝`() = runBlocking {
        assertTrue(repository.addSubject("物理"))
        assertTrue(repository.addSubject("化学"))
        assertFalse(repository.addSubject("物理"))
        assertEquals(2, repository.allSubjects().size)

        val physics = repository.allSubjects().first { it.name == "物理" }
        repository.removeSubject(physics)
        assertEquals(1, repository.allSubjects().size)
    }

    @Test
    fun `关键词搜索匹配题干与解析且组合筛选生效`() = runBlocking {
        repository.insert(sample(subject = "数学"))
        repository.insert(
            sample(subject = "物理").copy(
                ocrText = "求合力大小",
                analysis = "平行四边形法则"
            )
        )

        val byKeyword = repository.query("合力", null, null)
        assertEquals(1, byKeyword.size)
        val bySubject = repository.query("", "物理", null)
        assertEquals(1, bySubject.size)
        val byKnowledgePoint = repository.query("", null, "加法")
        assertEquals(1, byKnowledgePoint.size)
        val combined = repository.query("", "物理", "加法")
        assertEquals(0, combined.size)
    }
}
