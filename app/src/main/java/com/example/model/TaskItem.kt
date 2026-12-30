package com.example.model

data class TaskItem(
    val id: Long,
    val userId: String,
    val title: String,
    val description: String,
    val status: TaskStatus,
    val priority: TaskPriority,
    val dueDateMillis: Long?,
    val dueTimeMinutes: Int? = null,
    val reminderEnabled: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val subtasks: List<SubtaskItem> = emptyList()
) {
    val completedSubtasksCount: Int get() = subtasks.count { it.isCompleted }
    val totalSubtasksCount: Int get() = subtasks.size
}
