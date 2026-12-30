package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks WHERE userId = :userId ORDER BY sortOrder ASC, createdAt ASC")
    fun observeSubtasksForUser(userId: String): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE userId = :userId AND taskId = :taskId ORDER BY sortOrder ASC, createdAt ASC")
    fun observeSubtasksForTask(userId: String, taskId: Long): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE userId = :userId AND taskId = :taskId ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getSubtasksForTask(userId: String, taskId: Long): List<SubtaskEntity>

    @Query("SELECT * FROM subtasks WHERE userId = :userId ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getSubtasksForUser(userId: String): List<SubtaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subtask: SubtaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subtasks: List<SubtaskEntity>)

    @Query("UPDATE subtasks SET isCompleted = :isCompleted WHERE id = :subtaskId AND userId = :userId")
    suspend fun updateCompletion(userId: String, subtaskId: Long, isCompleted: Boolean)

    @Query("UPDATE subtasks SET title = :title WHERE id = :subtaskId AND userId = :userId")
    suspend fun updateTitle(userId: String, subtaskId: Long, title: String)

    @Query("DELETE FROM subtasks WHERE id = :subtaskId AND userId = :userId")
    suspend fun deleteById(userId: String, subtaskId: Long)
}
