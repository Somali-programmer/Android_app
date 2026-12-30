package com.example.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.TaskRepository
import com.example.model.TaskItem
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TaskDetailUiState {
    data object Loading : TaskDetailUiState
    data object NotFound : TaskDetailUiState
    data class Loaded(val task: TaskItem) : TaskDetailUiState
}

sealed interface TaskDetailEvent {
    data object Deleted : TaskDetailEvent
    data object Updated : TaskDetailEvent
    data class StatusChanged(val status: TaskStatus) : TaskDetailEvent
}

class TaskDetailViewModel(
    private val userId: String,
    private val taskId: Long,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<TaskDetailEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TaskDetailEvent> = _events.asSharedFlow()

    val uiState: StateFlow<TaskDetailUiState> = taskRepository.observeTask(userId, taskId)
        .map { task ->
            if (task == null) TaskDetailUiState.NotFound else TaskDetailUiState.Loaded(task)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TaskDetailUiState.Loading
        )

    fun updateStatus(status: TaskStatus) {
        viewModelScope.launch {
            taskRepository.updateStatus(userId, taskId, status)
                .onSuccess { _events.tryEmit(TaskDetailEvent.StatusChanged(status)) }
        }
    }

    fun updateTask(
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?,
        dueTimeMinutes: Int?,
        reminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            taskRepository.updateTask(
                userId, taskId, title, description, status, priority,
                dueDateMillis, dueTimeMinutes, reminderEnabled
            )
                .onSuccess { _events.tryEmit(TaskDetailEvent.Updated) }
        }
    }

    fun deleteTask() {
        viewModelScope.launch {
            taskRepository.deleteTask(userId, taskId)
                .onSuccess { _events.tryEmit(TaskDetailEvent.Deleted) }
        }
    }

    fun addSubtask(title: String) {
        viewModelScope.launch {
            taskRepository.addSubtask(userId, taskId, title)
        }
    }

    fun toggleSubtask(subtaskId: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            taskRepository.toggleSubtask(userId, subtaskId, isCompleted)
        }
    }

    fun deleteSubtask(subtaskId: Long) {
        viewModelScope.launch {
            taskRepository.deleteSubtask(userId, subtaskId)
        }
    }
}
