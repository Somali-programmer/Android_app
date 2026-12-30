package com.example.data.backup

import com.example.model.TaskItem
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class TaskFlowBackup(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<BackupTask> = emptyList()
)

@Serializable
data class BackupTask(
    val title: String,
    val description: String = "",
    val status: String = "PENDING",
    val priority: String = "MEDIUM",
    val dueDateMillis: Long? = null,
    val dueTimeMinutes: Int? = null,
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val subtasks: List<BackupSubtask> = emptyList()
)

@Serializable
data class BackupSubtask(
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

object TaskBackupManager {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportToJson(tasks: List<TaskItem>): String {
        val backup = TaskFlowBackup(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            tasks = tasks.map { task ->
                BackupTask(
                    title = task.title,
                    description = task.description,
                    status = task.status.storageKey,
                    priority = task.priority.storageKey,
                    dueDateMillis = task.dueDateMillis,
                    dueTimeMinutes = task.dueTimeMinutes,
                    reminderEnabled = task.reminderEnabled,
                    createdAt = task.createdAt,
                    updatedAt = task.updatedAt,
                    subtasks = task.subtasks.mapIndexed { index, sub ->
                        BackupSubtask(
                            title = sub.title,
                            isCompleted = sub.isCompleted,
                            sortOrder = index
                        )
                    }
                )
            }
        )
        return json.encodeToString(backup)
    }

    fun parseFromJson(rawJson: String): Result<TaskFlowBackup> = runCatching {
        val decoded = json.decodeFromString<TaskFlowBackup>(rawJson)
        val validTasks = decoded.tasks.filter { it.title.isNotBlank() }
        require(validTasks.isNotEmpty() || decoded.tasks.isEmpty()) {
            "Backup contains no valid tasks."
        }
        decoded.copy(tasks = validTasks)
    }
}
