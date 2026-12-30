package com.example.data.repository

import com.example.data.backup.BackupTask
import com.example.data.local.SubtaskDao
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.model.SubtaskItem
import com.example.model.TaskItem
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.notifications.TaskReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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
        dueDateMillis: Long?,
        dueTimeMinutes: Int?,
        reminderEnabled: Boolean
    ): Result<Long>

    suspend fun updateTask(
        userId: String,
        taskId: Long,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?,
        dueTimeMinutes: Int?,
        reminderEnabled: Boolean
    ): Result<Unit>

    suspend fun updateStatus(userId: String, taskId: Long, status: TaskStatus): Result<Unit>
    suspend fun deleteTask(userId: String, taskId: Long): Result<TaskItem?>
    suspend fun restoreTask(task: TaskItem): Result<Long>

    suspend fun addSubtask(userId: String, taskId: Long, title: String): Result<Long>
    suspend fun toggleSubtask(userId: String, subtaskId: Long, isCompleted: Boolean): Result<Unit>
    suspend fun deleteSubtask(userId: String, subtaskId: Long): Result<Unit>

    suspend fun importTasks(userId: String, backupTasks: List<BackupTask>): Result<Pair<Int, Int>>
}

class LocalTaskRepository(
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val reminderScheduler: TaskReminderScheduler
) : TaskRepository {

    override fun observeTasks(userId: String): Flow<List<TaskItem>> = combine(
        taskDao.observeTasksForUser(userId),
        subtaskDao.observeSubtasksForUser(userId)
    ) { tasks, subtasks ->
        val grouped = subtasks.groupBy { it.taskId }
        tasks.map { entity ->
            entity.toModel(grouped[entity.id].orEmpty().map { it.toModel() })
        }
    }

    override fun observeTask(userId: String, taskId: Long): Flow<TaskItem?> = combine(
        taskDao.observeTaskById(userId, taskId),
        subtaskDao.observeSubtasksForTask(userId, taskId)
    ) { task, subtasks ->
        task?.toModel(subtasks.map { it.toModel() })
    }

    override suspend fun createTask(
        userId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?,
        dueTimeMinutes: Int?,
        reminderEnabled: Boolean
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val now = System.currentTimeMillis()
            val entity = TaskEntity(
                userId = userId,
                title = cleanTitle,
                description = description.trim(),
                status = status.storageKey,
                priority = priority.storageKey,
                dueDateMillis = dueDateMillis,
                dueTimeMinutes = if (dueDateMillis != null) dueTimeMinutes else null,
                reminderEnabled = dueDateMillis != null && reminderEnabled,
                createdAt = now,
                updatedAt = now
            )
            val newId = taskDao.insert(entity)
            reminderScheduler.scheduleIfNeeded(entity.copy(id = newId).toModel(emptyList()))
            newId
        }
    }

    override suspend fun updateTask(
        userId: String,
        taskId: Long,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?,
        dueTimeMinutes: Int?,
        reminderEnabled: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val existing = taskDao.getTaskById(userId, taskId)
                ?: throw IllegalStateException("Task not found")
            val updated = existing.copy(
                title = cleanTitle,
                description = description.trim(),
                status = status.storageKey,
                priority = priority.storageKey,
                dueDateMillis = dueDateMillis,
                dueTimeMinutes = if (dueDateMillis != null) dueTimeMinutes else null,
                reminderEnabled = dueDateMillis != null && reminderEnabled,
                updatedAt = System.currentTimeMillis()
            )
            taskDao.update(updated)
            reminderScheduler.scheduleIfNeeded(updated.toModel(emptyList()))
        }
    }

    override suspend fun updateStatus(
        userId: String,
        taskId: Long,
        status: TaskStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            taskDao.updateStatus(
                userId = userId,
                taskId = taskId,
                status = status.storageKey,
                updatedAt = now
            )
            taskDao.getTaskById(userId, taskId)?.let { entity ->
                reminderScheduler.scheduleIfNeeded(entity.toModel(emptyList()))
            }
            Unit
        }
    }

    override suspend fun deleteTask(userId: String, taskId: Long): Result<TaskItem?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = taskDao.getTaskById(userId, taskId)
                val subtasks = subtaskDao.getSubtasksForTask(userId, taskId)
                val snapshot = existing?.toModel(subtasks.map { it.toModel() })
                reminderScheduler.cancel(taskId)
                taskDao.deleteById(userId, taskId)
                snapshot
            }
        }

    override suspend fun restoreTask(task: TaskItem): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val entity = TaskEntity(
                id = task.id,
                userId = task.userId,
                title = task.title,
                description = task.description,
                status = task.status.storageKey,
                priority = task.priority.storageKey,
                dueDateMillis = task.dueDateMillis,
                dueTimeMinutes = task.dueTimeMinutes,
                reminderEnabled = task.reminderEnabled,
                createdAt = task.createdAt,
                updatedAt = task.updatedAt
            )
            val restoredId = taskDao.insert(entity)
            if (task.subtasks.isNotEmpty()) {
                val restoredSubtasks = task.subtasks.mapIndexed { idx, sub ->
                    SubtaskEntity(
                        id = sub.id,
                        taskId = restoredId,
                        userId = task.userId,
                        title = sub.title,
                        isCompleted = sub.isCompleted,
                        sortOrder = idx,
                        createdAt = sub.createdAt
                    )
                }
                subtaskDao.insertAll(restoredSubtasks)
            }
            reminderScheduler.scheduleIfNeeded(task.copy(id = restoredId))
            restoredId
        }
    }

    override suspend fun addSubtask(userId: String, taskId: Long, title: String): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanTitle = title.trim()
                require(cleanTitle.isNotEmpty()) { "Subtask title cannot be empty" }
                val currentCount = subtaskDao.getSubtasksForTask(userId, taskId).size
                subtaskDao.insert(
                    SubtaskEntity(
                        taskId = taskId,
                        userId = userId,
                        title = cleanTitle,
                        isCompleted = false,
                        sortOrder = currentCount,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        }

    override suspend fun toggleSubtask(
        userId: String,
        subtaskId: Long,
        isCompleted: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            subtaskDao.updateCompletion(userId, subtaskId, isCompleted)
        }
    }

    override suspend fun deleteSubtask(userId: String, subtaskId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                subtaskDao.deleteById(userId, subtaskId)
            }
        }

    override suspend fun importTasks(
        userId: String,
        backupTasks: List<BackupTask>
    ): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            var taskCount = 0
            var subtaskCount = 0
            val now = System.currentTimeMillis()
            backupTasks.forEach { backup ->
                val cleanTitle = backup.title.trim()
                if (cleanTitle.isEmpty()) return@forEach
                val newTaskId = taskDao.insert(
                    TaskEntity(
                        userId = userId,
                        title = cleanTitle,
                        description = backup.description.trim(),
                        status = TaskStatus.fromStorageKey(backup.status).storageKey,
                        priority = TaskPriority.fromStorageKey(backup.priority).storageKey,
                        dueDateMillis = backup.dueDateMillis,
                        dueTimeMinutes = backup.dueTimeMinutes,
                        reminderEnabled = backup.dueDateMillis != null && backup.reminderEnabled,
                        createdAt = backup.createdAt,
                        updatedAt = now
                    )
                )
                taskCount++
                val validSubs = backup.subtasks.filter { it.title.isNotBlank() }
                if (validSubs.isNotEmpty()) {
                    subtaskDao.insertAll(
                        validSubs.mapIndexed { idx, sub ->
                            SubtaskEntity(
                                taskId = newTaskId,
                                userId = userId,
                                title = sub.title.trim(),
                                isCompleted = sub.isCompleted,
                                sortOrder = idx,
                                createdAt = now
                            )
                        }
                    )
                    subtaskCount += validSubs.size
                }
                taskDao.getTaskById(userId, newTaskId)?.let { entity ->
                    reminderScheduler.scheduleIfNeeded(entity.toModel(emptyList()))
                }
            }
            taskCount to subtaskCount
        }
    }

    private fun TaskEntity.toModel(subtasks: List<SubtaskItem>) = TaskItem(
        id = id,
        userId = userId,
        title = title,
        description = description,
        status = TaskStatus.fromStorageKey(status),
        priority = TaskPriority.fromStorageKey(priority),
        dueDateMillis = dueDateMillis,
        dueTimeMinutes = dueTimeMinutes,
        reminderEnabled = reminderEnabled,
        createdAt = createdAt,
        updatedAt = updatedAt,
        subtasks = subtasks
    )

    private fun SubtaskEntity.toModel() = SubtaskItem(
        id = id,
        taskId = taskId,
        userId = userId,
        title = title,
        isCompleted = isCompleted,
        sortOrder = sortOrder,
        createdAt = createdAt
    )
}
