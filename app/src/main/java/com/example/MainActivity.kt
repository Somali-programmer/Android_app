package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.di.AppContainer
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.notifications.TaskReminderReceiver
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthViewModel
import com.example.ui.detail.TaskDetailScreen
import com.example.ui.detail.TaskDetailViewModel
import com.example.ui.navigation.ProfileRoute
import com.example.ui.navigation.TaskDetailRoute
import com.example.ui.navigation.TasksRoute
import com.example.ui.profile.ProfileScreen
import com.example.ui.profile.ProfileViewModel
import com.example.ui.tasks.TasksScreen
import com.example.ui.tasks.TasksViewModel
import com.example.ui.theme.TaskFlowTheme
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTaskIdFromNotification = intent?.getLongExtra(
            TaskReminderReceiver.EXTRA_TASK_ID,
            -1L
        )?.takeIf { it > 0L }

        val container = (application as TaskFlowApp).container

        setContent {
            val themeMode by container.sessionManager.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.SYSTEM
            )
            val sessionState by container.authRepository.currentUser
                .map { SessionState.Ready(it) }
                .collectAsStateWithLifecycle(initialValue = SessionState.Loading)

            TaskFlowTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (val state = sessionState) {
                        SessionState.Loading -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                        is SessionState.Ready -> {
                            val user = state.user
                            if (user == null) {
                                val authViewModel: AuthViewModel = viewModel(
                                    factory = viewModelFactory {
                                        initializer { AuthViewModel(container.authRepository) }
                                    }
                                )
                                val authState by authViewModel.uiState.collectAsStateWithLifecycle()
                                AuthScreen(
                                    uiState = authState,
                                    onModeChange = authViewModel::setMode,
                                    onFullNameChange = authViewModel::onFullNameChange,
                                    onEmailChange = authViewModel::onEmailChange,
                                    onPasswordChange = authViewModel::onPasswordChange,
                                    onConfirmPasswordChange = authViewModel::onConfirmPasswordChange,
                                    onSubmit = authViewModel::submit
                                )
                            } else {
                                key(user.id) {
                                    AuthenticatedAppShell(
                                        user = user,
                                        container = container,
                                        initialTaskId = initialTaskIdFromNotification
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface SessionState {
    data object Loading : SessionState
    data class Ready(val user: UserProfile?) : SessionState
}

@Composable
private fun AuthenticatedAppShell(
    user: UserProfile,
    container: AppContainer,
    initialTaskId: Long? = null
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTasksSelected = currentDestination?.hasRoute<TasksRoute>() == true ||
        currentDestination?.hasRoute<TaskDetailRoute>() == true
    val isProfileSelected = currentDestination?.hasRoute<ProfileRoute>() == true
    val isDetailRoute = currentDestination?.hasRoute<TaskDetailRoute>() == true

    LaunchedEffect(initialTaskId) {
        if (initialTaskId != null && initialTaskId > 0L) {
            navController.navigate(TaskDetailRoute(initialTaskId))
        }
    }

    val navigateToTopLevel: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        val navHostContent: @Composable (Modifier) -> Unit = { hostModifier ->
            NavHost(
                navController = navController,
                startDestination = TasksRoute,
                modifier = hostModifier
            ) {
                composable<TasksRoute> {
                    val tasksViewModel: TasksViewModel = viewModel(
                        key = "tasks_${user.id}",
                        factory = viewModelFactory {
                            initializer {
                                TasksViewModel(user.id, container.taskRepository)
                            }
                        }
                    )
                    val uiState by tasksViewModel.uiState.collectAsStateWithLifecycle()
                    TasksScreen(
                        user = user,
                        uiState = uiState,
                        events = tasksViewModel.events,
                        onSelectStatus = tasksViewModel::setStatusFilter,
                        onSearchQueryChange = tasksViewModel::setSearchQuery,
                        onSortChange = tasksViewModel::setSortOption,
                        onResetFilters = tasksViewModel::resetFilters,
                        onOpenTaskDetail = { taskId ->
                            navController.navigate(TaskDetailRoute(taskId))
                        },
                        onCycleTaskStatus = tasksViewModel::cycleTaskStatus,
                        onToggleComplete = tasksViewModel::toggleComplete,
                        onRevertStatus = tasksViewModel::revertStatus,
                        onCreateTask = tasksViewModel::createTask,
                        onUpdateTask = tasksViewModel::updateTask,
                        onUpdateTaskStatus = tasksViewModel::updateTaskStatusWithUndo,
                        onDeleteTask = tasksViewModel::deleteTask,
                        onRestoreTask = tasksViewModel::restoreTask,
                        onAddSubtask = tasksViewModel::addSubtask,
                        onToggleSubtask = tasksViewModel::toggleSubtask,
                        onDeleteSubtask = tasksViewModel::deleteSubtask,
                        onAvatarClick = { navigateToTopLevel(ProfileRoute) }
                    )
                }

                composable<TaskDetailRoute> { entry ->
                    val route = entry.toRoute<TaskDetailRoute>()
                    val detailViewModel: TaskDetailViewModel = viewModel(
                        key = "detail_${user.id}_${route.taskId}",
                        factory = viewModelFactory {
                            initializer {
                                TaskDetailViewModel(user.id, route.taskId, container.taskRepository)
                            }
                        }
                    )
                    val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
                    TaskDetailScreen(
                        uiState = uiState,
                        events = detailViewModel.events,
                        onBack = { navController.popBackStack() },
                        onStatusSelected = detailViewModel::updateStatus,
                        onUpdateTask = detailViewModel::updateTask,
                        onDeleteTask = detailViewModel::deleteTask,
                        onAddSubtask = detailViewModel::addSubtask,
                        onToggleSubtask = detailViewModel::toggleSubtask,
                        onDeleteSubtask = detailViewModel::deleteSubtask
                    )
                }

                composable<ProfileRoute> {
                    val profileViewModel: ProfileViewModel = viewModel(
                        key = "profile_${user.id}",
                        factory = viewModelFactory {
                            initializer {
                                ProfileViewModel(
                                    initialUser = user,
                                    authRepository = container.authRepository,
                                    taskRepository = container.taskRepository,
                                    sessionManager = container.sessionManager,
                                    supabaseClient = container.supabaseClient
                                )
                            }
                        }
                    )
                    val uiState by profileViewModel.uiState.collectAsStateWithLifecycle()
                    ProfileScreen(
                        uiState = uiState,
                        events = profileViewModel.events,
                        onSaveProfile = profileViewModel::saveProfile,
                        onThemeModeChange = profileViewModel::setThemeMode,
                        onBuildBackupJson = profileViewModel::buildBackupJson,
                        onBackupExported = profileViewModel::onBackupExported,
                        onBackupExportFailed = profileViewModel::onBackupExportFailed,
                        onImportBackupJson = profileViewModel::importBackupJson,
                        onSaveSupabaseConfig = profileViewModel::saveSupabaseConfig,
                        onTestSupabaseConnection = profileViewModel::testSupabaseConnection,
                        onSignInSupabase = profileViewModel::signInSupabase,
                        onPushToSupabase = profileViewModel::pushToSupabase,
                        onPullFromSupabase = profileViewModel::pullFromSupabase,
                        onDisconnectSupabase = profileViewModel::disconnectSupabase,
                        onSignOut = profileViewModel::signOut
                    )
                }
            }
        }

        if (useNavRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (!isDetailRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = isTasksSelected,
                            onClick = { navigateToTopLevel(TasksRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isTasksSelected) Icons.Rounded.TaskAlt else Icons.Outlined.TaskAlt,
                                    contentDescription = stringResource(R.string.nav_tasks)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_tasks)) },
                            modifier = Modifier.testTag("nav_rail_tasks")
                        )
                        NavigationRailItem(
                            selected = isProfileSelected,
                            onClick = { navigateToTopLevel(ProfileRoute) },
                            icon = {
                                Icon(
                                    imageVector = if (isProfileSelected) Icons.Rounded.Person else Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.nav_profile)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_profile)) },
                            modifier = Modifier.testTag("nav_rail_profile")
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                navHostContent(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!isDetailRoute) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 2.dp
                        ) {
                            NavigationBarItem(
                                selected = isTasksSelected,
                                onClick = { navigateToTopLevel(TasksRoute) },
                                icon = {
                                    Icon(
                                        imageVector = if (isTasksSelected) Icons.Rounded.TaskAlt else Icons.Outlined.TaskAlt,
                                        contentDescription = stringResource(R.string.nav_tasks)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_tasks)) },
                                modifier = Modifier.testTag("nav_bar_tasks")
                            )
                            NavigationBarItem(
                                selected = isProfileSelected,
                                onClick = { navigateToTopLevel(ProfileRoute) },
                                icon = {
                                    Icon(
                                        imageVector = if (isProfileSelected) Icons.Rounded.Person else Icons.Outlined.Person,
                                        contentDescription = stringResource(R.string.nav_profile)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_profile)) },
                                modifier = Modifier.testTag("nav_bar_profile")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                navHostContent(
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                        .consumeWindowInsets(innerPadding)
                )
            }
        }
    }
}
