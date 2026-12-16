package com.cuotiben.app.data

import androidx.room.withTransaction

/**
 * QuestionRepository 的 Room 实现。
 * updateReview 组合纯算法 Sm2Scheduler 与事务写入。
 */
class QuestionRepositoryImpl(private val database: AppDatabase) : QuestionRepository {

    private val questionDao get() = database.questionDao()
    private val reviewLogDao get() = database.reviewLogDao()
    private val subjectDao get() = database.subjectDao()

    override suspend fun insert(q: Question): Long {
        if (q.subject.isNotBlank()) {
            subjectDao.insert(Subject(name = q.subject))
        }
        return questionDao.insert(q)
    }

    override suspend fun getDueQuestions(today: Long): List<Question> = questionDao.getDue(today)

    override suspend fun updateReview(q: Question, rating: Int): Question {
        val reviewedAt = System.currentTimeMillis()
        val updated = Sm2Scheduler.update(q, rating, reviewedAt)
        database.withTransaction {
            questionDao.update(updated)
            reviewLogDao.insert(ReviewLog(questionId = q.id, reviewDate = reviewedAt, rating = rating))
        }
        return updated
    }

    override suspend fun getAll(): List<Question> = questionDao.getAll()

    override suspend fun getById(id: Long): Question? = questionDao.getById(id)

    override suspend fun update(q: Question) {
        if (q.subject.isNotBlank()) {
            subjectDao.insert(Subject(name = q.subject))
        }
        questionDao.update(q)
    }

    override suspend fun delete(q: Question) {
        database.withTransaction {
            reviewLogDao.deleteByQuestionId(q.id)
            questionDao.deleteById(q.id)
        }
    }

    override suspend fun query(keyword: String, subject: String?, knowledgePoint: String?): List<Question> {
        val base = when {
            subject != null && knowledgePoint != null ->
                questionDao.getBySubjectAndKnowledgePoint(subject, knowledgePoint)
            subject != null -> questionDao.getBySubject(subject)
            knowledgePoint != null -> questionDao.getByKnowledgePoint(knowledgePoint)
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
        questionDao.getAllKnowledgePointTexts()
            .flatMap { it.split(',') }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

    override suspend fun reviewLogsSince(since: Long): List<ReviewLog> = reviewLogDao.getSince(since)

    override suspend fun allSubjects(): List<Subject> = subjectDao.getAll()

    override suspend fun addSubject(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return false
        return subjectDao.insert(Subject(name = trimmed)) != -1L
    }

    override suspend fun removeSubject(s: Subject) = subjectDao.deleteById(s.id)

    override suspend fun countBySubject(subject: String): Int = questionDao.countBySubject(subject)
}
