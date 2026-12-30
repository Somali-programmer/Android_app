package com.example.data.repository

import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.model.TaskItem
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface TaskRepository {
    fun observeTasks(userId: String): Flow<List<TaskItem>>
    fun observeTask(userId: String, taskId: Long): Flow<TaskItem?>
    suspend fun createTask(
        userId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?
    ): Result<Long>

    suspend fun updateTask(
        userId: String,
        taskId: Long,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?
    ): Result<Unit>

    suspend fun updateStatus(userId: String, taskId: Long, status: TaskStatus): Result<Unit>
    suspend fun deleteTask(userId: String, taskId: Long): Result<Unit>
}

class LocalTaskRepository(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun observeTasks(userId: String): Flow<List<TaskItem>> =
        taskDao.observeTasksForUser(userId).map { list -> list.map { it.toModel() } }

    override fun observeTask(userId: String, taskId: Long): Flow<TaskItem?> =
        taskDao.observeTaskById(userId, taskId).map { it?.toModel() }

    override suspend fun createTask(
        userId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val now = System.currentTimeMillis()
            taskDao.insert(
                TaskEntity(
                    userId = userId,
                    title = cleanTitle,
                    description = description.trim(),
                    status = status.storageKey,
                    priority = priority.storageKey,
                    dueDateMillis = dueDateMillis,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    override suspend fun updateTask(
        userId: String,
        taskId: Long,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val existing = taskDao.getTaskById(userId, taskId)
                ?: throw IllegalStateException("Task not found")
            taskDao.update(
                existing.copy(
                    title = cleanTitle,
                    description = description.trim(),
                    status = status.storageKey,
                    priority = priority.storageKey,
                    dueDateMillis = dueDateMillis,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateStatus(
        userId: String,
        taskId: Long,
        status: TaskStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            taskDao.updateStatus(
                userId = userId,
                taskId = taskId,
                status = status.storageKey,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    override suspend fun deleteTask(userId: String, taskId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                taskDao.deleteById(userId, taskId)
            }
        }

    private fun TaskEntity.toModel() = TaskItem(
        id = id,
        userId = userId,
        title = title,
        description = description,
        status = TaskStatus.fromStorageKey(status),
        priority = TaskPriority.fromStorageKey(priority),
        dueDateMillis = dueDateMillis,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
