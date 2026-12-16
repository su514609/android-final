package com.cuotiben.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ReviewLogDao {

    @Insert
    suspend fun insert(log: ReviewLog): Long

    @Query("DELETE FROM review_log WHERE questionId = :questionId")
    suspend fun deleteByQuestionId(questionId: Long)

    @Query("SELECT * FROM review_log WHERE reviewDate >= :since ORDER BY reviewDate ASC")
    suspend fun getSince(since: Long): List<ReviewLog>
}
