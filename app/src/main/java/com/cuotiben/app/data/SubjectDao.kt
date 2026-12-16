package com.cuotiben.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(s: Subject): Long

    @Query("SELECT * FROM subject ORDER BY id ASC")
    suspend fun getAll(): List<Subject>

    @Query("SELECT * FROM subject ORDER BY id ASC")
    fun observeAll(): Flow<List<Subject>>

    @Query("DELETE FROM subject WHERE id = :id")
    suspend fun deleteById(id: Long)
}
