package com.cuotiben.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

/**
 * QuestionRepository 的 Room 实现。
 * updateReview 组合纯算法 Sm2Scheduler 与事务写入；
 * 知识点以逗号字符串存在 question.knowledgePoints（展示/导出用），
 * 同时同步到 knowledge_point/question_kp 表支撑统计与按知识点复习。
 */
class QuestionRepositoryImpl(private val database: AppDatabase) : QuestionRepository {

    private val questionDao get() = database.questionDao()
    private val reviewLogDao get() = database.reviewLogDao()
    private val subjectDao get() = database.subjectDao()
    private val knowledgePointDao get() = database.knowledgePointDao()

    override suspend fun insert(q: Question): Long {
        var id = -1L
        database.withTransaction {
            if (q.subject.isNotBlank()) {
                subjectDao.insert(Subject(name = q.subject))
            }
            id = questionDao.insert(q)
            syncKnowledgePoints(id, q.knowledgePoints)
            knowledgePointDao.deleteOrphans()
        }
        return id
    }

    override suspend fun getDueQuestions(today: Long): List<Question> = questionDao.getDue(today)

    override suspend fun updateReview(
        q: Question,
        rating: Int,
        reviewedAt: Long,
        replaceLogAt: Long?
    ): Question {
        val updated = Sm2Scheduler.update(q, rating, reviewedAt)
        database.withTransaction {
            questionDao.update(updated)
            if (replaceLogAt != null) {
                reviewLogDao.deleteByQuestionIdAndDate(q.id, replaceLogAt)
            }
            reviewLogDao.insert(ReviewLog(questionId = q.id, reviewDate = reviewedAt, rating = rating))
        }
        return updated
    }

    override suspend fun getAll(): List<Question> = questionDao.getAll()

    override suspend fun getById(id: Long): Question? = questionDao.getById(id)

    override suspend fun update(q: Question) {
        database.withTransaction {
            if (q.subject.isNotBlank()) {
                subjectDao.insert(Subject(name = q.subject))
            }
            questionDao.update(q)
            syncKnowledgePoints(q.id, q.knowledgePoints)
            // 编辑知识点后清理不再被任何错题引用的旧知识点，避免筛选/统计出现空标签
            knowledgePointDao.deleteOrphans()
        }
    }

    override suspend fun delete(q: Question) {
        database.withTransaction {
            reviewLogDao.deleteByQuestionId(q.id)
            knowledgePointDao.deleteCrossRefsByQuestionId(q.id)
            questionDao.deleteById(q.id)
            knowledgePointDao.deleteOrphans()
        }
    }

    override suspend fun query(keyword: String, subject: String?, knowledgePoint: String?): List<Question> {
        val base = when {
            subject != null && knowledgePoint != null ->
                knowledgePointDao.getQuestionsBySubjectAndKp(subject, knowledgePoint)
            subject != null -> questionDao.getBySubject(subject)
            knowledgePoint != null -> knowledgePointDao.getQuestionsByKp(knowledgePoint)
            else -> questionDao.getAll()
        }
        if (keyword.isBlank()) return base
        return base.filter {
            it.ocrText.contains(keyword, ignoreCase = true) ||
                it.analysis.contains(keyword, ignoreCase = true)
        }
    }

    override suspend fun totalCount(): Int = questionDao.count()

    override suspend fun dueCount(today: Long): Int = questionDao.dueCount(today)

    override suspend fun masteredCount(): Int = questionDao.countByStatus(Question.STATUS_MASTERED)

    override suspend fun distinctKnowledgePoints(): List<String> =
        knowledgePointDao.getAll().map { it.name }

    override suspend fun reviewLogsSince(since: Long): List<ReviewLog> = reviewLogDao.getSince(since)

    override suspend fun allSubjects(): List<Subject> = subjectDao.getAll()

    override suspend fun addSubject(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return false
        return subjectDao.insert(Subject(name = trimmed)) != -1L
    }

    override suspend fun removeSubject(s: Subject) = subjectDao.deleteById(s.id)

    override suspend fun countBySubject(subject: String): Int = questionDao.countBySubject(subject)

    override suspend fun kpStats(): List<KpStat> =
        knowledgePointDao.getStats(Question.STATUS_MASTERED)

    override fun observeAll(): Flow<List<Question>> = questionDao.observeAll()

    override fun observeQuestion(id: Long): Flow<Question?> = questionDao.observeById(id)

    override fun observeSubjects(): Flow<List<Subject>> = subjectDao.observeAll()

    override fun observeKpStats(): Flow<List<KpStat>> =
        knowledgePointDao.observeStats(Question.STATUS_MASTERED)

    override fun observeReviewLogs(): Flow<List<ReviewLog>> = reviewLogDao.observeAll()

    private suspend fun syncKnowledgePoints(questionId: Long, knowledgePoints: String) {
        knowledgePointDao.deleteCrossRefsByQuestionId(questionId)
        knowledgePoints.split(',')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { name ->
                val kpId = knowledgePointDao.getByName(name)?.id
                    ?: knowledgePointDao.insert(KnowledgePoint(name = name))
                if (kpId > 0) {
                    knowledgePointDao.insertCrossRef(QuestionKnowledgePointCrossRef(questionId, kpId))
                }
            }
    }
}
