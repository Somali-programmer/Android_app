package com.example.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.model.TaskItem
import com.example.model.TaskPriority
import com.example.model.TaskStatus
import com.example.model.UserProfile
import com.example.ui.components.TaskCard
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.UserAvatar
import com.example.ui.components.labelRes
import com.example.ui.detail.TaskDetailPane
import com.example.ui.theme.LocalTaskFlowColors
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    user: UserProfile,
    uiState: TasksUiState,
    events: Flow<TasksEvent>,
    onSelectStatus: (TaskStatus?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortChange: (TaskSortOption) -> Unit,
    onResetFilters: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onCycleTaskStatus: (TaskItem) -> Unit,
    onToggleComplete: (TaskItem) -> Unit,
    onRevertStatus: (Long, TaskStatus) -> Unit,
    onCreateTask: (String, String, TaskStatus, TaskPriority, Long?, Int?, Boolean) -> Unit,
    onUpdateTask: (Long, String, String, TaskStatus, TaskPriority, Long?, Int?, Boolean) -> Unit,
    onUpdateTaskStatus: (TaskItem, TaskStatus) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onRestoreTask: (TaskItem) -> Unit,
    onAddSubtask: (Long, String) -> Unit,
    onToggleSubtask: (Long, Boolean) -> Unit,
    onDeleteSubtask: (Long) -> Unit,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var selectedTaskIdForPane by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is TasksEvent.StatusUpdated -> {
                    val statusLabel = context.getString(
                        when (event.newStatus) {
                            TaskStatus.PENDING -> R.string.status_pending
                            TaskStatus.IN_PROGRESS -> R.string.status_in_progress
                            TaskStatus.COMPLETED -> R.string.status_completed
                        }
                    )
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.tasks_status_updated, statusLabel),
                        actionLabel = context.getString(R.string.action_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onRevertStatus(event.taskId, event.previousStatus)
                    }
                }
                TasksEvent.TaskSaved -> snackbarHostState.showSnackbar(
                    context.getString(R.string.tasks_task_saved)
                )
                is TasksEvent.TaskDeleted -> {
                    if (selectedTaskIdForPane == event.snapshot.id) selectedTaskIdForPane = null
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.tasks_task_deleted),
                        actionLabel = context.getString(R.string.action_undo),
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onRestoreTask(event.snapshot)
                    }
                }
                is TasksEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.tasks_add_fab)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("add_task_fab")
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isTwoPane = maxWidth >= 840.dp
            if (isTwoPane) {
                val selectedTask = uiState.allTasks.firstOrNull { it.id == selectedTaskIdForPane }
                Row(modifier = Modifier.fillMaxSize()) {
                    TasksListContent(
                        user = user,
                        uiState = uiState,
                        selectedTaskId = selectedTask?.id,
                        onSelectStatus = onSelectStatus,
                        onSearchQueryChange = onSearchQueryChange,
                        onSortChange = onSortChange,
                        onResetFilters = onResetFilters,
                        onTaskClick = { selectedTaskIdForPane = it.id },
                        onCycleTaskStatus = onCycleTaskStatus,
                        onSwipeComplete = onToggleComplete,
                        onSwipeDelete = { onDeleteTask(it.id) },
                        onAvatarClick = onAvatarClick,
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                    ) {
                        if (selectedTask != null) {
                            TaskDetailPane(
                                task = selectedTask,
                                onStatusSelected = { onUpdateTaskStatus(selectedTask, it) },
                                onEditClick = { editingTask = selectedTask },
                                onDeleteConfirmed = { onDeleteTask(selectedTask.id) },
                                onAddSubtask = { title -> onAddSubtask(selectedTask.id, title) },
                                onToggleSubtask = onToggleSubtask,
                                onDeleteSubtask = onDeleteSubtask,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            DetailPlaceholderPane(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    TasksListContent(
                        user = user,
                        uiState = uiState,
                        selectedTaskId = null,
                        onSelectStatus = onSelectStatus,
                        onSearchQueryChange = onSearchQueryChange,
                        onSortChange = onSortChange,
                        onResetFilters = onResetFilters,
                        onTaskClick = { onOpenTaskDetail(it.id) },
                        onCycleTaskStatus = onCycleTaskStatus,
                        onSwipeComplete = onToggleComplete,
                        onSwipeDelete = { onDeleteTask(it.id) },
                        onAvatarClick = onAvatarClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }

    if (showCreateSheet) {
        TaskEditorSheet(
            initialTask = null,
            onDismiss = { showCreateSheet = false },
            onSave = { title, desc, status, priority, dueDate, dueTime, reminder ->
                onCreateTask(title, desc, status, priority, dueDate, dueTime, reminder)
                showCreateSheet = false
            }
        )
    }

    editingTask?.let { task ->
        TaskEditorSheet(
            initialTask = task,
            onDismiss = { editingTask = null },
            onSave = { title, desc, status, priority, dueDate, dueTime, reminder ->
                onUpdateTask(task.id, title, desc, status, priority, dueDate, dueTime, reminder)
                editingTask = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TasksListContent(
    user: UserProfile,
    uiState: TasksUiState,
    selectedTaskId: Long?,
    onSelectStatus: (TaskStatus?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortChange: (TaskSortOption) -> Unit,
    onResetFilters: () -> Unit,
    onTaskClick: (TaskItem) -> Unit,
    onCycleTaskStatus: (TaskItem) -> Unit,
    onSwipeComplete: (TaskItem) -> Unit,
    onSwipeDelete: (TaskItem) -> Unit,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstName = user.fullName.trim().substringBefore(" ").ifEmpty { user.fullName }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val semantic = LocalTaskFlowColors.current

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.tasks_greeting, firstName),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = onAvatarClick,
                    modifier = Modifier.testTag("header_profile_button")
                ) {
                    UserAvatar(fullName = user.fullName, size = 40.dp)
                }
            }
        }

        item(key = "progress_card") {
            ProgressSummaryCard(uiState = uiState)
        }

        item(key = "search_sort") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.tasks_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.tasks_search_clear)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tasks_search_input")
                )

                Box {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    ) {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier.testTag("tasks_sort_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = stringResource(R.string.tasks_sort_desc),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        val options = listOf(
                            TaskSortOption.RECENTLY_UPDATED to R.string.tasks_sort_updated,
                            TaskSortOption.DUE_DATE to R.string.tasks_sort_due,
                            TaskSortOption.PRIORITY to R.string.tasks_sort_priority
                        )
                        options.forEach { (option, labelRes) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(labelRes)) },
                                trailingIcon = if (uiState.sortOption == option) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null) }
                                } else null,
                                onClick = {
                                    onSortChange(option)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        item(key = "status_filters") {
            StatusFilterRow(
                selectedStatus = uiState.selectedStatus,
                totalCount = uiState.totalCount,
                pendingCount = uiState.pendingCount,
                inProgressCount = uiState.inProgressCount,
                completedCount = uiState.completedCount,
                onSelectStatus = onSelectStatus
            )
        }

        if (uiState.isLoading) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (uiState.visibleTasks.isEmpty()) {
            item(key = "empty_state") {
                EmptyTasksState(
                    hasActiveFilter = uiState.hasActiveFilter,
                    onResetFilters = onResetFilters
                )
            }
        } else {
            items(
                items = uiState.visibleTasks,
                key = { it.id }
            ) { task ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        when (value) {
                            SwipeToDismissBoxValue.StartToEnd -> {
                                onSwipeComplete(task)
                                false
                            }
                            SwipeToDismissBoxValue.EndToStart -> {
                                onSwipeDelete(task)
                                true
                            }
                            SwipeToDismissBoxValue.Settled -> false
                        }
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    modifier = Modifier
                        .animateItem()
                        .clip(RoundedCornerShape(18.dp)),
                    backgroundContent = {
                        val direction = dismissState.dismissDirection
                        val bgColor by animateColorAsState(
                            targetValue = when (direction) {
                                SwipeToDismissBoxValue.StartToEnd -> semantic.completedContainer
                                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                                SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            label = "swipe_bg"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(bgColor)
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = when (direction) {
                                SwipeToDismissBoxValue.StartToEnd -> Arrangement.Start
                                SwipeToDismissBoxValue.EndToStart -> Arrangement.End
                                SwipeToDismissBoxValue.Settled -> Arrangement.Center
                            }
                        ) {
                            if (direction == SwipeToDismissBoxValue.StartToEnd) {
                                Icon(
                                    imageVector = if (task.status == TaskStatus.COMPLETED) {
                                        Icons.Rounded.Undo
                                    } else {
                                        Icons.Rounded.CheckCircle
                                    },
                                    contentDescription = stringResource(
                                        if (task.status == TaskStatus.COMPLETED) R.string.swipe_reopen_label
                                        else R.string.swipe_complete_label
                                    ),
                                    tint = semantic.completed
                                )
                            } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(R.string.swipe_delete_label),
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                ) {
                    TaskCard(
                        task = task,
                        isSelected = task.id == selectedTaskId,
                        onClick = { onTaskClick(task) },
                        onCycleStatus = { onCycleTaskStatus(task) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressSummaryCard(uiState: TasksUiState) {
    val semantic = LocalTaskFlowColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = uiState.completionFraction,
        animationSpec = spring(),
        label = "progress_anim"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.tasks_summary_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = stringResource(
                            R.string.tasks_summary_subtitle,
                            uiState.completedCount,
                            uiState.totalCount
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
                Text(
                    text = "${(uiState.completionFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = if (semantic.isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondaryContainer,
                trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryCounter(
                    label = stringResource(R.string.status_pending),
                    count = uiState.pendingCount,
                    modifier = Modifier.weight(1f)
                )
                SummaryCounter(
                    label = stringResource(R.string.status_in_progress),
                    count = uiState.inProgressCount,
                    modifier = Modifier.weight(1f)
                )
                SummaryCounter(
                    label = stringResource(R.string.status_completed),
                    count = uiState.completedCount,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryCounter(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusFilterRow(
    selectedStatus: TaskStatus?,
    totalCount: Int,
    pendingCount: Int,
    inProgressCount: Int,
    completedCount: Int,
    onSelectStatus: (TaskStatus?) -> Unit
) {
    val semantic = LocalTaskFlowColors.current

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            FilterChip(
                selected = selectedStatus == null,
                onClick = { onSelectStatus(null) },
                label = { Text("${stringResource(R.string.status_all)} ($totalCount)") },
                modifier = Modifier.testTag("filter_chip_all")
            )
        }
        items(TaskStatus.entries) { status ->
            val count = when (status) {
                TaskStatus.PENDING -> pendingCount
                TaskStatus.IN_PROGRESS -> inProgressCount
                TaskStatus.COMPLETED -> completedCount
            }
            val selected = selectedStatus == status
            FilterChip(
                selected = selected,
                onClick = { onSelectStatus(if (selected) null else status) },
                label = { Text("${stringResource(status.labelRes())} ($count)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = semantic.containerFor(status),
                    selectedLabelColor = semantic.colorFor(status)
                ),
                modifier = Modifier.testTag("filter_chip_${status.storageKey.lowercase()}")
            )
        }
    }
}

@Composable
private fun EmptyTasksState(
    hasActiveFilter: Boolean,
    onResetFilters: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_tasks)
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_empty_tasks,
            contentDescription = stringResource(R.string.tasks_empty_image_desc),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .widthIn(max = 220.dp)
                .fillMaxWidth(0.65f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(22.dp))
        )
        Text(
            text = stringResource(
                if (hasActiveFilter) R.string.tasks_filtered_empty_title
                else R.string.tasks_empty_title
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(
                if (hasActiveFilter) R.string.tasks_filtered_empty_subtitle
                else R.string.tasks_empty_subtitle
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        AnimatedVisibility(visible = hasActiveFilter) {
            TextButton(
                onClick = onResetFilters,
                modifier = Modifier.testTag("reset_filters_button")
            ) {
                Text(stringResource(R.string.tasks_action_reset_filters))
            }
        }
    }
}

@Composable
private fun DetailPlaceholderPane(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.4f))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.TaskAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.tasks_detail_placeholder_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.tasks_detail_placeholder_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
