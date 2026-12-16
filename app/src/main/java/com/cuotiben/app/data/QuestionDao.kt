package com.cuotiben.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface QuestionDao {

    @Insert
    suspend fun insert(q: Question): Long

    @Update
    suspend fun update(q: Question)

    @Query("SELECT * FROM question ORDER BY createdAt DESC")
    suspend fun getAll(): List<Question>

    @Query("SELECT * FROM question WHERE id = :id")
    suspend fun getById(id: Long): Question?

    @Query("SELECT * FROM question WHERE dueDate <= :today ORDER BY dueDate ASC, createdAt ASC")
    suspend fun getDue(today: Long): List<Question>

    @Query("DELETE FROM question WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM question")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM question WHERE dueDate <= :today")
    suspend fun dueCount(today: Long): Int

    @Query("SELECT COUNT(*) FROM question WHERE status = :status")
    suspend fun countByStatus(status: String): Int

    @Query("SELECT COUNT(*) FROM question WHERE subject = :subject")
    suspend fun countBySubject(subject: String): Int

    @Query("SELECT * FROM question WHERE subject = :subject ORDER BY createdAt DESC")
    suspend fun getBySubject(subject: String): List<Question>

    @Query("SELECT * FROM question WHERE knowledgePoints LIKE '%' || :kp || '%' ORDER BY createdAt DESC")
    suspend fun getByKnowledgePoint(kp: String): List<Question>

    @Query("SELECT * FROM question WHERE subject = :subject AND knowledgePoints LIKE '%' || :kp || '%' ORDER BY createdAt DESC")
    suspend fun getBySubjectAndKnowledgePoint(subject: String, kp: String): List<Question>

    @Query("SELECT DISTINCT knowledgePoints FROM question")
    suspend fun getAllKnowledgePointTexts(): List<String>
}
