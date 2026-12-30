package com.example.model

enum class TaskPriority(val storageKey: String, val sortWeight: Int) {
    LOW("LOW", 0),
    MEDIUM("MEDIUM", 1),
    HIGH("HIGH", 2);

    companion object {
        fun fromStorageKey(key: String): TaskPriority =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: MEDIUM
    }
}
