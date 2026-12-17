package com.cuotiben.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewLogDao {

    @Insert
    suspend fun insert(log: ReviewLog): Long

    @Query("DELETE FROM review_log WHERE questionId = :questionId")
    suspend fun deleteByQuestionId(questionId: Long)

    @Query("DELETE FROM review_log WHERE questionId = :questionId AND reviewDate = :reviewDate")
    suspend fun deleteByQuestionIdAndDate(questionId: Long, reviewDate: Long): Int

    @Query("SELECT * FROM review_log WHERE reviewDate >= :since ORDER BY reviewDate ASC")
    suspend fun getSince(since: Long): List<ReviewLog>

    @Query("SELECT * FROM review_log ORDER BY reviewDate ASC")
    fun observeAll(): Flow<List<ReviewLog>>
}
