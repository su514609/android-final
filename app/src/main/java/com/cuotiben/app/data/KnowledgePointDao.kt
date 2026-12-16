package com.cuotiben.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** 知识点统计项：名称、关联题数、其中已掌握题数 */
data class KpStat(
    val name: String,
    val cnt: Int,
    val mastered: Int
)

@Dao
interface KnowledgePointDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(kp: KnowledgePoint): Long

    @Query("SELECT * FROM knowledge_point WHERE name = :name")
    suspend fun getByName(name: String): KnowledgePoint?

    @Query("SELECT * FROM knowledge_point ORDER BY name ASC")
    suspend fun getAll(): List<KnowledgePoint>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(ref: QuestionKnowledgePointCrossRef): Long

    @Query("DELETE FROM question_kp WHERE questionId = :questionId")
    suspend fun deleteCrossRefsByQuestionId(questionId: Long)

    /** 删除不再关联任何错题的孤儿知识点 */
    @Query("DELETE FROM knowledge_point WHERE NOT EXISTS (SELECT 1 FROM question_kp WHERE question_kp.kpId = knowledge_point.id)")
    suspend fun deleteOrphans()

    @Query(
        """
        SELECT kp.name AS name, COUNT(qk.questionId) AS cnt,
               SUM(CASE WHEN q.status = :masteredStatus THEN 1 ELSE 0 END) AS mastered
        FROM knowledge_point kp
        JOIN question_kp qk ON kp.id = qk.kpId
        JOIN question q ON q.id = qk.questionId
        GROUP BY kp.id ORDER BY cnt DESC, kp.name ASC
        """
    )
    suspend fun getStats(masteredStatus: String): List<KpStat>

    @Query(
        """
        SELECT kp.name AS name, COUNT(qk.questionId) AS cnt,
               SUM(CASE WHEN q.status = :masteredStatus THEN 1 ELSE 0 END) AS mastered
        FROM knowledge_point kp
        JOIN question_kp qk ON kp.id = qk.kpId
        JOIN question q ON q.id = qk.questionId
        GROUP BY kp.id ORDER BY cnt DESC, kp.name ASC
        """
    )
    fun observeStats(masteredStatus: String): Flow<List<KpStat>>

    @Query(
        """
        SELECT q.* FROM question q
        JOIN question_kp qk ON q.id = qk.questionId
        JOIN knowledge_point kp ON kp.id = qk.kpId
        WHERE kp.name = :kp ORDER BY q.createdAt DESC
        """
    )
    suspend fun getQuestionsByKp(kp: String): List<Question>

    @Query(
        """
        SELECT q.* FROM question q
        JOIN question_kp qk ON q.id = qk.questionId
        JOIN knowledge_point kp ON kp.id = qk.kpId
        WHERE q.subject = :subject AND kp.name = :kp ORDER BY q.createdAt DESC
        """
    )
    suspend fun getQuestionsBySubjectAndKp(subject: String, kp: String): List<Question>
}
