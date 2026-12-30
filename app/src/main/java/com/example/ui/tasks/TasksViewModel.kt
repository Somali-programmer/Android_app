package com.example.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.TaskRepository
import com.example.model.TaskItem
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskSortOption {
    RECENTLY_UPDATED,
    DUE_DATE,
    PRIORITY
}

sealed interface TasksEvent {
    data class StatusUpdated(
        val taskId: Long,
        val previousStatus: TaskStatus,
        val newStatus: TaskStatus
    ) : TasksEvent
    data object TaskSaved : TasksEvent
    data class TaskDeleted(val snapshot: TaskItem) : TasksEvent
    data class Error(val message: String) : TasksEvent
}

data class TasksUiState(
    val allTasks: List<TaskItem> = emptyList(),
    val visibleTasks: List<TaskItem> = emptyList(),
    val selectedStatus: TaskStatus? = null,
    val searchQuery: String = "",
    val sortOption: TaskSortOption = TaskSortOption.RECENTLY_UPDATED,
    val pendingCount: Int = 0,
    val inProgressCount: Int = 0,
    val completedCount: Int = 0,
    val isLoading: Boolean = true
) {
    val totalCount: Int get() = allTasks.size
    val completionFraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val hasActiveFilter: Boolean
        get() = selectedStatus != null || searchQuery.isNotBlank()
}

class TasksViewModel(
    private val userId: String,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val selectedStatus = MutableStateFlow<TaskStatus?>(null)
    private val searchQuery = MutableStateFlow("")
    private val sortOption = MutableStateFlow(TaskSortOption.RECENTLY_UPDATED)

    private val _events = MutableSharedFlow<TasksEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TasksEvent> = _events.asSharedFlow()

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeTasks(userId),
        selectedStatus,
        searchQuery,
        sortOption
    ) { tasks, statusFilter, query, sort ->
        val trimmedQuery = query.trim().lowercase()
        val filtered = tasks.filter { task ->
            val matchesStatus = statusFilter == null || task.status == statusFilter
            val matchesQuery = trimmedQuery.isEmpty() ||
                task.title.lowercase().contains(trimmedQuery) ||
                task.description.lowercase().contains(trimmedQuery) ||
                task.subtasks.any { it.title.lowercase().contains(trimmedQuery) }
            matchesStatus && matchesQuery
        }
        val sorted = when (sort) {
            TaskSortOption.RECENTLY_UPDATED -> filtered.sortedByDescending { it.updatedAt }
            TaskSortOption.DUE_DATE -> filtered.sortedWith(
                compareBy<TaskItem> { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE }
                    .thenByDescending { it.priority.sortWeight }
            )
            TaskSortOption.PRIORITY -> filtered.sortedWith(
                compareByDescending<TaskItem> { it.priority.sortWeight }
                    .thenByDescending { it.updatedAt }
            )
        }
        TasksUiState(
            allTasks = tasks,
            visibleTasks = sorted,
            selectedStatus = statusFilter,
            searchQuery = query,
            sortOption = sort,
            pendingCount = tasks.count { it.status == TaskStatus.PENDING },
            inProgressCount = tasks.count { it.status == TaskStatus.IN_PROGRESS },
            completedCount = tasks.count { it.status == TaskStatus.COMPLETED },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasksUiState(isLoading = true)
    )

    fun setStatusFilter(status: TaskStatus?) {
        selectedStatus.value = status
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setSortOption(option: TaskSortOption) {
        sortOption.value = option
    }

    fun resetFilters() {
        selectedStatus.value = null
        searchQuery.value = ""
    }

    fun createTask(
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDateMillis: Long?,
        dueTimeMinutes: Int?,
        reminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            taskRepository.createTask(
                userId, title, description, status, priority,
                dueDateMillis, dueTimeMinutes, reminderEnabled
            )
                .onSuccess { _events.tryEmit(TasksEvent.TaskSaved) }
                .onFailure { _events.tryEmit(TasksEvent.Error(it.message ?: "Save failed")) }
        }
    }

    fun updateTask(
        taskId: Long,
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
                .onSuccess { _events.tryEmit(TasksEvent.TaskSaved) }
                .onFailure { _events.tryEmit(TasksEvent.Error(it.message ?: "Update failed")) }
        }
    }

    fun cycleTaskStatus(task: TaskItem) {
        updateTaskStatusWithUndo(task, task.status.next())
    }

    fun toggleComplete(task: TaskItem) {
        val target = if (task.status == TaskStatus.COMPLETED) TaskStatus.PENDING else TaskStatus.COMPLETED
        updateTaskStatusWithUndo(task, target)
    }

    fun updateTaskStatusWithUndo(task: TaskItem, status: TaskStatus) {
        if (task.status == status) return
        val previous = task.status
        viewModelScope.launch {
            taskRepository.updateStatus(userId, task.id, status)
                .onSuccess { _events.tryEmit(TasksEvent.StatusUpdated(task.id, previous, status)) }
                .onFailure { _events.tryEmit(TasksEvent.Error(it.message ?: "Status update failed")) }
        }
    }

    fun revertStatus(taskId: Long, previousStatus: TaskStatus) {
        viewModelScope.launch {
            taskRepository.updateStatus(userId, taskId, previousStatus)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            taskRepository.deleteTask(userId, taskId)
                .onSuccess { snapshot ->
                    if (snapshot != null) _events.tryEmit(TasksEvent.TaskDeleted(snapshot))
                }
                .onFailure { _events.tryEmit(TasksEvent.Error(it.message ?: "Delete failed")) }
        }
    }

    fun restoreTask(snapshot: TaskItem) {
        viewModelScope.launch {
            taskRepository.restoreTask(snapshot)
        }
    }

    fun addSubtask(taskId: Long, title: String) {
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
