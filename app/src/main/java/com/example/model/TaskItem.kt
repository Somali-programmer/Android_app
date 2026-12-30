package com.example.model

data class TaskItem(
    val id: Long,
    val userId: String,
    val title: String,
    val description: String,
    val status: TaskStatus,
    val priority: TaskPriority,
    val dueDateMillis: Long?,
    val createdAt: Long,
    val updatedAt: Long
)
