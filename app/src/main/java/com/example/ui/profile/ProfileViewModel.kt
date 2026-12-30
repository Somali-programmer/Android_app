package com.example.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionManager
import com.example.data.repository.AuthRepository
import com.example.data.repository.TaskRepository
import com.example.model.TaskStatus
import com.example.model.ThemeMode
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: UserProfile,
    val totalTasks: Int = 0,
    val pendingCount: Int = 0,
    val inProgressCount: Int = 0,
    val completedCount: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    val completionPercent: Int
        get() = if (totalTasks == 0) 0 else ((completedCount * 100f) / totalTasks).toInt()
}

sealed interface ProfileEvent {
    data object ProfileSaved : ProfileEvent
    data object NameRequired : ProfileEvent
}

class ProfileViewModel(
    initialUser: UserProfile,
    private val authRepository: AuthRepository,
    taskRepository: TaskRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _events = MutableSharedFlow<ProfileEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ProfileEvent> = _events.asSharedFlow()

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.currentUser,
        taskRepository.observeTasks(initialUser.id),
        sessionManager.themeMode
    ) { user, tasks, theme ->
        ProfileUiState(
            user = user ?: initialUser,
            totalTasks = tasks.size,
            pendingCount = tasks.count { it.status == TaskStatus.PENDING },
            inProgressCount = tasks.count { it.status == TaskStatus.IN_PROGRESS },
            completedCount = tasks.count { it.status == TaskStatus.COMPLETED },
            themeMode = theme
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProfileUiState(user = initialUser)
    )

    fun saveProfile(fullName: String, bio: String) {
        if (fullName.trim().isEmpty()) {
            _events.tryEmit(ProfileEvent.NameRequired)
            return
        }
        viewModelScope.launch {
            authRepository.updateProfile(uiState.value.user.id, fullName, bio)
                .onSuccess { _events.tryEmit(ProfileEvent.ProfileSaved) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            sessionManager.setThemeMode(mode)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }
}
