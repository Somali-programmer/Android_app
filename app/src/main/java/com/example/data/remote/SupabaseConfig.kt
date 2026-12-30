package com.example.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class SupabaseConfig(
    val projectUrl: String = "",
    val anonKey: String = "",
    val isEnabled: Boolean = false,
    val lastSyncMillis: Long? = null
) {
    val isConfigured: Boolean
        get() = projectUrl.trim().startsWith("https://") && anonKey.trim().isNotEmpty()

    val normalizedUrl: String
        get() = projectUrl.trim().trimEnd('/')
}

@Serializable
data class SupabaseAuthSession(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = "",
    val user: SupabaseAuthUser? = null
)

@Serializable
data class SupabaseAuthUser(
    val id: String = "",
    val email: String? = null
)

@Serializable
data class RemoteTaskDto(
    @SerialName("local_id") val localId: Long,
    @SerialName("user_id") val userId: String,
    val title: String,
    val description: String = "",
    val status: String,
    val priority: String,
    @SerialName("due_date_millis") val dueDateMillis: Long? = null,
    @SerialName("due_time_minutes") val dueTimeMinutes: Int? = null,
    @SerialName("reminder_enabled") val reminderEnabled: Boolean = false,
    @SerialName("created_at_millis") val createdAtMillis: Long,
    @SerialName("updated_at_millis") val updatedAtMillis: Long
)

@Serializable
data class RemoteSubtaskDto(
    @SerialName("local_id") val localId: Long,
    @SerialName("task_local_id") val taskLocalId: Long,
    @SerialName("user_id") val userId: String,
    val title: String,
    @SerialName("is_completed") val isCompleted: Boolean = false,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("created_at_millis") val createdAtMillis: Long
)
