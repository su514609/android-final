package com.cuotiben.app.data

import kotlinx.coroutines.flow.Flow

/**
 * 错题仓库接口：并行开发时冻结的数据接口，UI 层只依赖本接口。
 */
interface QuestionRepository {

    suspend fun insert(q: Question): Long

    suspend fun getDueQuestions(today: Long): List<Question>

    /**
     * 按自评更新复习计划并写入复习记录，返回更新后的错题。
     * reviewedAt 为本次复习时间；replaceLogAt 非空时先删除该时刻写下的记录（同一题改评时使用）。
     */
    suspend fun updateReview(
        q: Question,
        rating: Int,
        reviewedAt: Long = System.currentTimeMillis(),
        replaceLogAt: Long? = null
    ): Question

    suspend fun getAll(): List<Question>

    suspend fun getById(id: Long): Question?

    /** 覆盖式更新错题全部字段（编辑模式使用） */
    suspend fun update(q: Question)

    suspend fun delete(q: Question)

    /** 组合查询：关键词 / 科目 / 知识点，空值表示不过滤 */
    suspend fun query(keyword: String = "", subject: String? = null, knowledgePoint: String? = null): List<Question>

    suspend fun totalCount(): Int

    suspend fun dueCount(today: Long): Int

    suspend fun masteredCount(): Int

    suspend fun distinctKnowledgePoints(): List<String>

    suspend fun reviewLogsSince(since: Long): List<ReviewLog>

    suspend fun allSubjects(): List<Subject>

    /** 返回 false 表示科目已存在 */
    suspend fun addSubject(name: String): Boolean

    suspend fun removeSubject(s: Subject)

    /** 某科目下关联的错题数量 */
    suspend fun countBySubject(subject: String): Int

    /** 知识点统计（名称、题数、已掌握数），按题数降序 */
    suspend fun kpStats(): List<KpStat>

    // ---- 响应式查询：数据变化自动推送，供 ViewModel 订阅 ----

    fun observeAll(): Flow<List<Question>>

    fun observeQuestion(id: Long): Flow<Question?>

    fun observeSubjects(): Flow<List<Subject>>

    fun observeKpStats(): Flow<List<KpStat>>

    fun observeReviewLogs(): Flow<List<ReviewLog>>
}
