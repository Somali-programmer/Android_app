package com.example.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupSubtask
import com.example.data.backup.BackupTask
import com.example.data.backup.TaskBackupManager
import com.example.data.local.SessionManager
import com.example.data.remote.RemoteSubtaskDto
import com.example.data.remote.RemoteTaskDto
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseRestClient
import com.example.data.repository.AuthRepository
import com.example.data.repository.TaskRepository
import com.example.model.TaskItem
import com.example.model.TaskStatus
import com.example.model.ThemeMode
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: UserProfile,
    val totalTasks: Int = 0,
    val pendingCount: Int = 0,
    val inProgressCount: Int = 0,
    val completedCount: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val supabaseConfig: SupabaseConfig = SupabaseConfig(),
    val isSupabaseSignedIn: Boolean = false,
    val isSupabaseBusy: Boolean = false
) {
    val completionPercent: Int
        get() = if (totalTasks == 0) 0 else ((completedCount * 100f) / totalTasks).toInt()
}

sealed interface ProfileEvent {
    data object ProfileSaved : ProfileEvent
    data object NameRequired : ProfileEvent
    data class Message(val text: String) : ProfileEvent
    data class BackupExported(val count: Int) : ProfileEvent
    data class BackupExportFailed(val reason: String) : ProfileEvent
    data class BackupImported(val taskCount: Int, val subtaskCount: Int) : ProfileEvent
    data class BackupImportFailed(val reason: String) : ProfileEvent
    data class SupabasePushed(val taskCount: Int, val subtaskCount: Int) : ProfileEvent
    data class SupabasePulled(val taskCount: Int) : ProfileEvent
    data object SupabaseSaved : ProfileEvent
    data object SupabaseDisconnected : ProfileEvent
    data object SupabaseAuthRequired : ProfileEvent
}

class ProfileViewModel(
    initialUser: UserProfile,
    private val authRepository: AuthRepository,
    private val taskRepository: TaskRepository,
    private val sessionManager: SessionManager,
    private val supabaseClient: SupabaseRestClient
) : ViewModel() {

    private val isSupabaseBusy = MutableStateFlow(false)
    private val _events = MutableSharedFlow<ProfileEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ProfileEvent> = _events.asSharedFlow()

    val uiState: StateFlow<ProfileUiState> = combine(
        combine(
            authRepository.currentUser,
            taskRepository.observeTasks(initialUser.id),
            sessionManager.themeMode
        ) { user, tasks, theme -> Triple(user ?: initialUser, tasks, theme) },
        combine(
            sessionManager.supabaseConfig,
            sessionManager.supabaseAccessToken,
            isSupabaseBusy
        ) { config, token, busy -> Triple(config, !token.isNullOrBlank(), busy) }
    ) { (user, tasks, theme), (config, signedIn, busy) ->
        ProfileUiState(
            user = user,
            totalTasks = tasks.size,
            pendingCount = tasks.count { it.status == TaskStatus.PENDING },
            inProgressCount = tasks.count { it.status == TaskStatus.IN_PROGRESS },
            completedCount = tasks.count { it.status == TaskStatus.COMPLETED },
            themeMode = theme,
            supabaseConfig = config,
            isSupabaseSignedIn = signedIn,
            isSupabaseBusy = busy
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

    suspend fun buildBackupJson(): Pair<String, Int> {
        val tasks: List<TaskItem> = taskRepository.observeTasks(uiState.value.user.id).first()
        return TaskBackupManager.exportToJson(tasks) to tasks.size
    }

    fun onBackupExported(count: Int) {
        _events.tryEmit(ProfileEvent.BackupExported(count))
    }

    fun onBackupExportFailed(reason: String) {
        _events.tryEmit(ProfileEvent.BackupExportFailed(reason))
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            TaskBackupManager.parseFromJson(rawJson)
                .onSuccess { backup ->
                    taskRepository.importTasks(uiState.value.user.id, backup.tasks)
                        .onSuccess { (taskCount, subtaskCount) ->
                            _events.tryEmit(ProfileEvent.BackupImported(taskCount, subtaskCount))
                        }
                        .onFailure {
                            _events.tryEmit(ProfileEvent.BackupImportFailed(it.message ?: "Save error"))
                        }
                }
                .onFailure {
                    _events.tryEmit(ProfileEvent.BackupImportFailed(it.message ?: "Invalid JSON"))
                }
        }
    }

    fun saveSupabaseConfig(projectUrl: String, anonKey: String) {
        viewModelScope.launch {
            sessionManager.saveSupabaseConfig(
                projectUrl = projectUrl,
                anonKey = anonKey,
                enabled = projectUrl.trim().startsWith("https://") && anonKey.trim().isNotEmpty()
            )
            _events.tryEmit(ProfileEvent.SupabaseSaved)
        }
    }

    fun testSupabaseConnection(projectUrl: String, anonKey: String) {
        val candidate = SupabaseConfig(
            projectUrl = projectUrl,
            anonKey = anonKey,
            isEnabled = true
        )
        viewModelScope.launch {
            isSupabaseBusy.value = true
            supabaseClient.testConnection(candidate)
                .onSuccess { msg -> _events.tryEmit(ProfileEvent.Message(msg)) }
                .onFailure { err -> _events.tryEmit(ProfileEvent.Message(err.message ?: "Connection failed")) }
            isSupabaseBusy.value = false
        }
    }

    fun signInSupabase(email: String, password: String) {
        val config = uiState.value.supabaseConfig
        viewModelScope.launch {
            isSupabaseBusy.value = true
            supabaseClient.signInWithEmail(config, email, password)
                .onSuccess { session ->
                    val uid = session.user?.id.orEmpty()
                    if (session.accessToken.isNotBlank() && uid.isNotBlank()) {
                        sessionManager.saveSupabaseSession(session.accessToken, uid)
                        _events.tryEmit(ProfileEvent.Message("Signed in: ${session.user?.email ?: uid}"))
                    } else {
                        _events.tryEmit(ProfileEvent.Message("Sign-in succeeded but no session token returned."))
                    }
                }
                .onFailure { err ->
                    _events.tryEmit(ProfileEvent.Message(err.message ?: "Supabase sign-in failed"))
                }
            isSupabaseBusy.value = false
        }
    }

    fun pushToSupabase() {
        viewModelScope.launch {
            val config = sessionManager.supabaseConfig.first()
            val token = sessionManager.supabaseAccessToken.first()
            val remoteUid = sessionManager.supabaseUserId.first()
            if (token.isNullOrBlank() || remoteUid.isNullOrBlank()) {
                _events.tryEmit(ProfileEvent.SupabaseAuthRequired)
                return@launch
            }
            isSupabaseBusy.value = true
            val localTasks = taskRepository.observeTasks(uiState.value.user.id).first()
            val taskDtos = localTasks.map { task ->
                RemoteTaskDto(
                    localId = task.id,
                    userId = remoteUid,
                    title = task.title,
                    description = task.description,
                    status = task.status.storageKey,
                    priority = task.priority.storageKey,
                    dueDateMillis = task.dueDateMillis,
                    dueTimeMinutes = task.dueTimeMinutes,
                    reminderEnabled = task.reminderEnabled,
                    createdAtMillis = task.createdAt,
                    updatedAtMillis = task.updatedAt
                )
            }
            val subtaskDtos = localTasks.flatMap { task ->
                task.subtasks.mapIndexed { idx, sub ->
                    RemoteSubtaskDto(
                        localId = sub.id,
                        taskLocalId = task.id,
                        userId = remoteUid,
                        title = sub.title,
                        isCompleted = sub.isCompleted,
                        sortOrder = idx,
                        createdAtMillis = sub.createdAt
                    )
                }
            }
            val taskResult = supabaseClient.upsertTasks(config, token, taskDtos)
            val subtaskResult = if (taskResult.isSuccess) {
                supabaseClient.upsertSubtasks(config, token, subtaskDtos)
            } else Result.failure(taskResult.exceptionOrNull() ?: Exception("Task sync failed"))

            if (subtaskResult.isSuccess) {
                sessionManager.updateSupabaseLastSync(System.currentTimeMillis())
                _events.tryEmit(ProfileEvent.SupabasePushed(taskDtos.size, subtaskDtos.size))
            } else {
                _events.tryEmit(
                    ProfileEvent.Message(subtaskResult.exceptionOrNull()?.message ?: "Push failed")
                )
            }
            isSupabaseBusy.value = false
        }
    }

    fun pullFromSupabase() {
        viewModelScope.launch {
            val config = sessionManager.supabaseConfig.first()
            val token = sessionManager.supabaseAccessToken.first()
            val remoteUid = sessionManager.supabaseUserId.first()
            if (token.isNullOrBlank() || remoteUid.isNullOrBlank()) {
                _events.tryEmit(ProfileEvent.SupabaseAuthRequired)
                return@launch
            }
            isSupabaseBusy.value = true
            val tasksRes = supabaseClient.fetchTasks(config, token, remoteUid)
            val subtasksRes = if (tasksRes.isSuccess) {
                supabaseClient.fetchSubtasks(config, token, remoteUid)
            } else Result.failure(tasksRes.exceptionOrNull() ?: Exception("Fetch failed"))

            if (tasksRes.isSuccess && subtasksRes.isSuccess) {
                val remoteTasks = tasksRes.getOrThrow()
                val remoteSubsByTask = subtasksRes.getOrThrow().groupBy { it.taskLocalId }
                val backupTasks = remoteTasks.map { rt ->
                    BackupTask(
                        title = rt.title,
                        description = rt.description,
                        status = rt.status,
                        priority = rt.priority,
                        dueDateMillis = rt.dueDateMillis,
                        dueTimeMinutes = rt.dueTimeMinutes,
                        reminderEnabled = rt.reminderEnabled,
                        createdAt = rt.createdAtMillis,
                        updatedAt = rt.updatedAtMillis,
                        subtasks = remoteSubsByTask[rt.localId].orEmpty().map { rs ->
                            BackupSubtask(
                                title = rs.title,
                                isCompleted = rs.isCompleted,
                                sortOrder = rs.sortOrder
                            )
                        }
                    )
                }
                taskRepository.importTasks(uiState.value.user.id, backupTasks)
                    .onSuccess { (count, _) ->
                        sessionManager.updateSupabaseLastSync(System.currentTimeMillis())
                        _events.tryEmit(ProfileEvent.SupabasePulled(count))
                    }
                    .onFailure {
                        _events.tryEmit(ProfileEvent.Message(it.message ?: "Local merge failed"))
                    }
            } else {
                _events.tryEmit(
                    ProfileEvent.Message(subtasksRes.exceptionOrNull()?.message ?: "Pull failed")
                )
            }
            isSupabaseBusy.value = false
        }
    }

    fun disconnectSupabase() {
        viewModelScope.launch {
            sessionManager.saveSupabaseConfig("", "", false)
            _events.tryEmit(ProfileEvent.SupabaseDisconnected)
        }
    }
}
