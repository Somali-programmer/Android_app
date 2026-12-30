package com.example.di

import android.content.Context
import com.example.data.local.SessionManager
import com.example.data.local.TaskFlowDatabase
import com.example.data.remote.SupabaseRestClient
import com.example.data.repository.AuthRepository
import com.example.data.repository.LocalAuthRepository
import com.example.data.repository.LocalTaskRepository
import com.example.data.repository.TaskRepository
import com.example.notifications.TaskReminderScheduler

class AppContainer(context: Context) {
    private val database: TaskFlowDatabase = TaskFlowDatabase.getInstance(context)
    val sessionManager: SessionManager = SessionManager(context)
    val reminderScheduler: TaskReminderScheduler = TaskReminderScheduler(context)
    val supabaseClient: SupabaseRestClient = SupabaseRestClient()
    val authRepository: AuthRepository = LocalAuthRepository(database.userDao(), sessionManager)
    val taskRepository: TaskRepository = LocalTaskRepository(
        taskDao = database.taskDao(),
        subtaskDao = database.subtaskDao(),
        reminderScheduler = reminderScheduler
    )
}
