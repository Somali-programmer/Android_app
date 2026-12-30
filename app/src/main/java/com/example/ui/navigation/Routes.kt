package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object AuthRoute

@Serializable
data object TasksRoute

@Serializable
data class TaskDetailRoute(val taskId: Long)

@Serializable
data object ProfileRoute
