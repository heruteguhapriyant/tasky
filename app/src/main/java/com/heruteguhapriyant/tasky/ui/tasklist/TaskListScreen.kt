package com.heruteguhapriyant.tasky.ui.tasklist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heruteguhapriyant.tasky.domain.model.Priority
import com.heruteguhapriyant.tasky.domain.repository.TaskSortOption
import com.heruteguhapriyant.tasky.domain.repository.TaskStatusFilter
import com.heruteguhapriyant.tasky.ui.components.TaskCard
import com.heruteguhapriyant.tasky.ui.theme.AccentSkyBlue
import com.heruteguhapriyant.tasky.ui.theme.CategoryPillBg
import com.heruteguhapriyant.tasky.ui.theme.CategoryPillText
import com.heruteguhapriyant.tasky.ui.theme.FilterActiveGreen
import com.heruteguhapriyant.tasky.ui.theme.OnFilterActiveGreen
import com.heruteguhapriyant.tasky.ui.theme.PriorityHighBg
import com.heruteguhapriyant.tasky.ui.theme.PriorityHighText
import com.heruteguhapriyant.tasky.ui.theme.PriorityLowBg
import com.heruteguhapriyant.tasky.ui.theme.PriorityLowText
import com.heruteguhapriyant.tasky.ui.theme.PriorityMediumBg
import com.heruteguhapriyant.tasky.ui.theme.PriorityMediumText
import com.heruteguhapriyant.tasky.ui.theme.StatusOverdue
import kotlinx.coroutines.flow.collectLatest

@Composable
fun TaskListScreen(
    viewModel: TaskListViewModel = hiltViewModel(),
    onNavigateToCreateTask: () -> Unit = {},
    onNavigateToTaskDetail: (Int) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(key1 = true) {
        viewModel.eventFlow.collectLatest { event ->
            when (event) {
                is TaskListUiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreateTask,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create Task",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Screen Title + Sort Menu Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Box {
                    val sortLabel = when (uiState.selectedSortOption) {
                        TaskSortOption.NEWEST -> "Terbaru"
                        TaskSortOption.PRIORITY_HIGH_FIRST -> "Prioritas"
                        TaskSortOption.DEADLINE_SOONEST -> "Deadline"
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSortMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Urutkan",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = sortLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        val options = listOf(
                            TaskSortOption.NEWEST to "Terbaru",
                            TaskSortOption.PRIORITY_HIGH_FIRST to "Prioritas Tertinggi",
                            TaskSortOption.DEADLINE_SOONEST to "Deadline Terdekat"
                        )
                        options.forEach { (option, title) ->
                            DropdownMenuItem(
                                text = { Text(title) },
                                trailingIcon = if (uiState.selectedSortOption == option) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    viewModel.onSortOptionSelected(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                placeholder = {
                    Text(
                        text = "Cari tugas berdasarkan judul...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.outline,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Status Filter Chips Row (PRD 9: Semua / Pending / Completed / Overdue)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChipPill(
                        label = "Semua",
                        selected = uiState.selectedFilter == TaskStatusFilter.ALL,
                        onClick = { viewModel.onFilterSelected(TaskStatusFilter.ALL) }
                    )
                }
                item {
                    FilterChipPill(
                        label = "Pending",
                        selected = uiState.selectedFilter == TaskStatusFilter.PENDING,
                        onClick = { viewModel.onFilterSelected(TaskStatusFilter.PENDING) }
                    )
                }
                item {
                    FilterChipPill(
                        label = "Completed",
                        selected = uiState.selectedFilter == TaskStatusFilter.COMPLETED,
                        onClick = { viewModel.onFilterSelected(TaskStatusFilter.COMPLETED) }
                    )
                }
                item {
                    FilterChipPill(
                        label = "Overdue",
                        selected = uiState.selectedFilter == TaskStatusFilter.OVERDUE,
                        onClick = { viewModel.onFilterSelected(TaskStatusFilter.OVERDUE) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Priority Filter Chips Row (V2-M1)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val isAllPriority = uiState.selectedPriority == null
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.onPriorityFilterSelected(null) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAllPriority) AccentSkyBlue.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isAllPriority) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = "Semua Prioritas",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isAllPriority) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                items(listOf(Priority.HIGH, Priority.MEDIUM, Priority.LOW)) { prio ->
                    val isSelected = uiState.selectedPriority == prio
                    val (bgColor, textColor, label) = when (prio) {
                        Priority.HIGH -> Triple(PriorityHighBg, PriorityHighText, "High")
                        Priority.MEDIUM -> Triple(PriorityMediumBg, PriorityMediumText, "Medium")
                        Priority.LOW -> Triple(PriorityLowBg, PriorityLowText, "Low")
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.onPriorityFilterSelected(prio) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) bgColor else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) textColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp
                            ),
                            color = if (isSelected) textColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Category Filter Chips Row (Scrollable)
            if (uiState.categories.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        val isAllCat = uiState.selectedCategoryId == null
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.onCategoryFilterSelected(null) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isAllCat) AccentSkyBlue.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isAllCat) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = "Semua Kategori",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isAllCat) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    items(uiState.categories, key = { it.id }) { cat ->
                        val isSelected = uiState.selectedCategoryId == cat.id
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.onCategoryFilterSelected(cat.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) CategoryPillBg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) CategoryPillText else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = cat.icon, fontSize = 11.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isSelected) CategoryPillText else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val hasNoFilteredTasks = uiState.overdueTasks.isEmpty() &&
                uiState.pendingTasks.isEmpty() &&
                uiState.completedTasks.isEmpty()

            if (hasNoFilteredTasks) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        if (uiState.totalTaskCount == 0) {
                            Text(text = "📝", fontSize = 42.sp)
                            Text(
                                text = "Belum ada tugas, yuk buat yang pertama!",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                ),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ketuk tombol + di bawah untuk mencatat tugas baru Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(text = "🔍", fontSize = 42.sp)
                            Text(
                                text = "Tidak ada task yang cocok",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                ),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Coba ubah kata kunci pencarian atau sesuaikan filter status, prioritas, dan kategori Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Overdue Section
                    if (uiState.overdueTasks.isNotEmpty()) {
                        item(key = "header_overdue") {
                            SectionHeader(
                                title = "Overdue (${uiState.overdueTasks.size})",
                                isAlert = true
                            )
                        }
                        items(uiState.overdueTasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                category = uiState.categoriesMap[task.categoryId],
                                onToggleCompleted = { viewModel.toggleTaskCompletion(task.id) },
                                onClick = { onNavigateToTaskDetail(task.id) }
                            )
                        }
                    }

                    // Pending Section
                    if (uiState.pendingTasks.isNotEmpty()) {
                        item(key = "header_pending") {
                            if (uiState.overdueTasks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            SectionHeader(title = "Pending (${uiState.pendingTasks.size})")
                        }
                        items(uiState.pendingTasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                category = uiState.categoriesMap[task.categoryId],
                                onToggleCompleted = { viewModel.toggleTaskCompletion(task.id) },
                                onClick = { onNavigateToTaskDetail(task.id) }
                            )
                        }
                    }

                    // Completed Section
                    if (uiState.completedTasks.isNotEmpty()) {
                        item(key = "header_completed") {
                            if (uiState.overdueTasks.isNotEmpty() || uiState.pendingTasks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            SectionHeader(title = "Completed (${uiState.completedTasks.size})")
                        }
                        items(uiState.completedTasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                category = uiState.categoriesMap[task.categoryId],
                                onToggleCompleted = { viewModel.toggleTaskCompletion(task.id) },
                                onClick = { onNavigateToTaskDetail(task.id) }
                            )
                        }
                    }

                    item(key = "footer_spacer") {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    isAlert: Boolean = false
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        ),
        color = if (isAlert) StatusOverdue else MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) FilterActiveGreen else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp
                ),
                color = if (selected) OnFilterActiveGreen else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
