package com.example.model

data class SubtaskItem(
    val id: Long,
    val taskId: Long,
    val userId: String,
    val title: String,
    val isCompleted: Boolean,
    val sortOrder: Int,
    val createdAt: Long
)
