package com.example.model

enum class TaskStatus(val storageKey: String, val sortOrder: Int) {
    PENDING("PENDING", 0),
    IN_PROGRESS("IN_PROGRESS", 1),
    COMPLETED("COMPLETED", 2);

    fun next(): TaskStatus = when (this) {
        PENDING -> IN_PROGRESS
        IN_PROGRESS -> COMPLETED
        COMPLETED -> PENDING
    }

    companion object {
        fun fromStorageKey(key: String): TaskStatus =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: PENDING
    }
}
