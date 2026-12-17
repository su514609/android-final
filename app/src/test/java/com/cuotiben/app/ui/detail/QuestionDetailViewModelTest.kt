package com.cuotiben.app.ui.detail

import com.cuotiben.app.data.KpStat
import com.cuotiben.app.data.Question
import com.cuotiben.app.data.QuestionRepository
import com.cuotiben.app.data.ReviewLog
import com.cuotiben.app.data.Subject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 详情页 ViewModel 回归测试：stateIn 的初始 null 不得被误判为「题目不存在」，
 * 否则详情页会在数据库真正返回前立刻 finish（列表点不开的根因）。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuestionDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakeRepository : QuestionRepository {
        val questionFlow = MutableSharedFlow<Question?>()

        override fun observeQuestion(id: Long): Flow<Question?> = questionFlow

        override suspend fun insert(q: Question): Long = TODO()
        override suspend fun getDueQuestions(today: Long): List<Question> = TODO()
        override suspend fun updateReview(q: Question, rating: Int, reviewedAt: Long, replaceLogAt: Long?): Question = TODO()
        override suspend fun getAll(): List<Question> = TODO()
        override suspend fun getById(id: Long): Question? = TODO()
        override suspend fun update(q: Question) = TODO()
        override suspend fun delete(q: Question) = TODO()
        override suspend fun query(keyword: String, subject: String?, knowledgePoint: String?): List<Question> = TODO()
        override suspend fun totalCount(): Int = TODO()
        override suspend fun dueCount(today: Long): Int = TODO()
        override suspend fun masteredCount(): Int = TODO()
        override suspend fun distinctKnowledgePoints(): List<String> = TODO()
        override suspend fun reviewLogsSince(since: Long): List<ReviewLog> = TODO()
        override suspend fun allSubjects(): List<Subject> = TODO()
        override suspend fun addSubject(name: String): Boolean = TODO()
        override suspend fun removeSubject(s: Subject) = TODO()
        override suspend fun countBySubject(subject: String): Int = TODO()
        override suspend fun kpStats(): List<KpStat> = TODO()
        override fun observeAll(): Flow<List<Question>> = TODO()
        override fun observeSubjects(): Flow<List<Subject>> = TODO()
        override fun observeKpStats(): Flow<List<KpStat>> = TODO()
        override fun observeReviewLogs(): Flow<List<ReviewLog>> = TODO()
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `首次订阅的初始 null 不判为已加载`() = runTest(dispatcher) {
        val repository = FakeRepository()
        val viewModel = QuestionDetailViewModel(repository)
        viewModel.load(7L)
        val received = mutableListOf<Question?>()
        val job = launch { viewModel.question.collect { received.add(it) } }
        runCurrent()
        assertEquals(listOf<Question?>(null), received)
        assertFalse("数据库尚未返回时不得判为已加载", viewModel.isLoaded)
        job.cancel()
    }

    @Test
    fun `数据库发出真实记录后才判为已加载`() = runTest(dispatcher) {
        val repository = FakeRepository()
        val viewModel = QuestionDetailViewModel(repository)
        viewModel.load(7L)
        val received = mutableListOf<Question?>()
        val job = launch { viewModel.question.collect { received.add(it) } }
        runCurrent()
        val question = Question(id = 7, ocrText = "1+1=?")
        repository.questionFlow.emit(question)
        runCurrent()
        assertEquals(question, received.last())
        assertTrue(viewModel.isLoaded)
        job.cancel()
    }
}
