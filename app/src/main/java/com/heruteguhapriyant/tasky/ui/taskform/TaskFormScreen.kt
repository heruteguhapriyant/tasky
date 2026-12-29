package com.heruteguhapriyant.tasky.ui.taskform

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heruteguhapriyant.tasky.domain.model.Priority
import com.heruteguhapriyant.tasky.domain.model.RecurrenceFrequency
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import com.heruteguhapriyant.tasky.ui.theme.AccentSkyBlue
import com.heruteguhapriyant.tasky.ui.theme.OnAccentSkyBlue
import com.heruteguhapriyant.tasky.ui.theme.PriorityHighBg
import com.heruteguhapriyant.tasky.ui.theme.PriorityHighText
import com.heruteguhapriyant.tasky.ui.theme.PriorityLowBg
import com.heruteguhapriyant.tasky.ui.theme.PriorityLowText
import com.heruteguhapriyant.tasky.ui.theme.PriorityMediumBg
import com.heruteguhapriyant.tasky.ui.theme.PriorityMediumText
import com.heruteguhapriyant.tasky.util.DateTimeUtils
import kotlinx.coroutines.flow.collectLatest
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormScreen(
    viewModel: TaskFormViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showProjectDropdown by remember { mutableStateOf(false) }
    var showGoalDropdown by remember { mutableStateOf(false) }
    var showStatusDropdown by remember { mutableStateOf(false) }
    var showRecurrenceDropdown by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState.hasUnsavedChanges) {
        viewModel.onBackRequested()
    }

    LaunchedEffect(key1 = true) {
        viewModel.eventFlow.collectLatest { event ->
            when (event) {
                is TaskFormUiEvent.SaveSuccess -> onNavigateBack()
                is TaskFormUiEvent.ConfirmDiscard -> onNavigateBack()
                is TaskFormUiEvent.ShowError -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissDiscardDialog,
            title = {
                Text(
                    text = "Batalkan Perubahan?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Anda memiliki perubahan yang belum disimpan. Yakin ingin keluar dari halaman ini?")
            },
            confirmButton = {
                Button(
                    onClick = viewModel::onConfirmDiscard,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Keluar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissDiscardDialog) {
                    Text("Lanjut Edit")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) "Edit Task" else "Create Task",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = viewModel::onBackRequested) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Task Title Label & Input (1-100 chars)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Task Title",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = viewModel::onTitleChanged,
                    placeholder = {
                        Text(
                            text = "e.g. Belajar Kotlin",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    },
                    isError = uiState.titleError != null,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.titleError ?: "",
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "${uiState.title.length}/100",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // Description Label & Input (optional, max 1000 chars)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Description",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
                OutlinedTextField(
                    value = uiState.description,
                    onValueChange = viewModel::onDescriptionChanged,
                    placeholder = {
                        Text(
                            text = "Tambahkan deskripsi (opsional)...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    },
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "${uiState.description.length}/1000",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    maxLines = 4
                )
            }

            // Category Picker (Required)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
                Box {
                    FormSelectPill(
                        text = "${uiState.selectedCategory?.icon ?: ""} ${uiState.selectedCategory?.name ?: "Pilih Kategori"}",
                        onClick = { showCategoryDropdown = true }
                    )
                    DropdownMenu(
                        expanded = showCategoryDropdown,
                        onDismissRequest = { showCategoryDropdown = false }
                    ) {
                        uiState.availableCategories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text("${category.icon} ${category.name}") },
                                onClick = {
                                    viewModel.onCategorySelected(category)
                                    showCategoryDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            // Project & Goal Optional Pickers (V2-M4)
            if (uiState.availableProjects.isNotEmpty() || uiState.availableGoals.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.availableProjects.isNotEmpty()) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Project (Opsional)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            )
                            Box {
                                FormSelectPill(
                                    text = uiState.selectedProject?.name ?: "Tanpa Project",
                                    onClick = { showProjectDropdown = true }
                                )
                                DropdownMenu(
                                    expanded = showProjectDropdown,
                                    onDismissRequest = { showProjectDropdown = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Tanpa Project") },
                                        onClick = {
                                            viewModel.onProjectSelected(null)
                                            showProjectDropdown = false
                                        }
                                    )
                                    uiState.availableProjects.forEach { proj ->
                                        DropdownMenuItem(
                                            text = { Text(proj.name) },
                                            onClick = {
                                                viewModel.onProjectSelected(proj)
                                                showProjectDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.availableGoals.isNotEmpty()) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Goal (Opsional)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            )
                            Box {
                                FormSelectPill(
                                    text = uiState.selectedGoal?.title ?: "Tanpa Goal",
                                    onClick = { showGoalDropdown = true }
                                )
                                DropdownMenu(
                                    expanded = showGoalDropdown,
                                    onDismissRequest = { showGoalDropdown = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Tanpa Goal") },
                                        onClick = {
                                            viewModel.onGoalSelected(null)
                                            showGoalDropdown = false
                                        }
                                    )
                                    uiState.availableGoals.forEach { goal ->
                                        DropdownMenuItem(
                                            text = { Text(goal.title) },
                                            onClick = {
                                                viewModel.onGoalSelected(goal)
                                                showGoalDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Priority Picker (V2-M1)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Priority.entries.forEach { priority ->
                        val isSelected = uiState.priority == priority
                        val (bgColor, textColor, label) = when (priority) {
                            Priority.LOW -> Triple(PriorityLowBg, PriorityLowText, "Low")
                            Priority.MEDIUM -> Triple(PriorityMediumBg, PriorityMediumText, "Medium")
                            Priority.HIGH -> Triple(PriorityHighBg, PriorityHighText, "High")
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.onPrioritySelected(priority) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) bgColor else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) textColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    ),
                                    color = if (isSelected) textColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Deadline Section: Date (optional) + Time (optional, PRD 4.1)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Deadline (Opsional)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    )
                    if (uiState.dueDate != null) {
                        TextButton(onClick = viewModel::onClearDeadline) {
                            Text(
                                text = "Hapus Deadline",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Date Picker Pill
                    Box(modifier = Modifier.weight(1f)) {
                        val dateLabel = if (uiState.dueDate != null) {
                            DateTimeUtils.formatDate(uiState.dueDate)
                        } else {
                            "Pilih tanggal"
                        }
                        FormSelectPill(
                            text = dateLabel,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Tanggal",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                val cal = Calendar.getInstance()
                                if (uiState.dueDate != null) {
                                    cal.timeInMillis = uiState.dueDate!!
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        cal.set(Calendar.YEAR, year)
                                        cal.set(Calendar.MONTH, month)
                                        cal.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                        if (!uiState.hasDueTime) {
                                            cal.set(Calendar.HOUR_OF_DAY, 0)
                                            cal.set(Calendar.MINUTE, 0)
                                            cal.set(Calendar.SECOND, 0)
                                            cal.set(Calendar.MILLISECOND, 0)
                                        }
                                        viewModel.onDateSelected(
                                            dateMillis = cal.timeInMillis,
                                            preserveTime = uiState.hasDueTime
                                        )
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        )
                    }

                    // Optional Time Picker Pill (active once a date is chosen)
                    if (uiState.dueDate != null) {
                        Box(modifier = Modifier.weight(1f)) {
                            val timeLabel = if (uiState.hasDueTime) {
                                DateTimeUtils.formatTime(uiState.dueDate)
                            } else {
                                "Tambah jam"
                            }
                            FormSelectPill(
                                text = timeLabel,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = "Jam",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingAction = if (uiState.hasDueTime) {
                                    {
                                        IconButton(
                                            onClick = viewModel::onClearTime,
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Hapus jam",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    val cal = Calendar.getInstance().apply {
                                        timeInMillis = uiState.dueDate!!
                                        if (!uiState.hasDueTime) {
                                            val now = Calendar.getInstance()
                                            set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
                                            set(Calendar.MINUTE, now.get(Calendar.MINUTE))
                                        }
                                    }
                                    TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            cal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                            cal.set(Calendar.MINUTE, minute)
                                            cal.set(Calendar.SECOND, 0)
                                            cal.set(Calendar.MILLISECOND, 0)
                                            viewModel.onTimeSelected(cal.timeInMillis)
                                        },
                                        cal.get(Calendar.HOUR_OF_DAY),
                                        cal.get(Calendar.MINUTE),
                                        true
                                    ).show()
                                }
                            )
                        }
                    }
                }

                if (uiState.dueDate != null && !uiState.hasDueTime) {
                    Text(
                        text = "Tanpa jam: deadline berlaku sampai 23:59:59 waktu lokal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Recurring Task Selector (V2-M3)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pengulangan (Opsional)",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
                Box {
                    val repeatLabel = when (uiState.recurrenceFrequency) {
                        null -> "Tidak berulang"
                        RecurrenceFrequency.DAILY -> "Harian (Daily)"
                        RecurrenceFrequency.WEEKLY -> "Mingguan (Weekly)"
                        RecurrenceFrequency.MONTHLY -> "Bulanan (Monthly)"
                    }
                    FormSelectPill(
                        text = repeatLabel,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = "Pengulangan",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = { showRecurrenceDropdown = true }
                    )
                    DropdownMenu(
                        expanded = showRecurrenceDropdown,
                        onDismissRequest = { showRecurrenceDropdown = false }
                    ) {
                        listOf(
                            null to "Tidak berulang",
                            RecurrenceFrequency.DAILY to "Harian (Daily)",
                            RecurrenceFrequency.WEEKLY to "Mingguan (Weekly)",
                            RecurrenceFrequency.MONTHLY to "Bulanan (Monthly)"
                        ).forEach { (freq, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    viewModel.onRecurrenceSelected(freq)
                                    showRecurrenceDropdown = false
                                }
                            )
                        }
                    }
                }
                if (uiState.recurrenceFrequency != null) {
                    Text(
                        text = "Saat tugas ditandai selesai, jadwal berikutnya akan dibuat otomatis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Status Picker (shown in Edit mode or available for user)
            if (uiState.isEditMode) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    )
                    Box {
                        FormSelectPill(
                            text = if (uiState.status == TaskStatus.COMPLETED) "Completed" else "To Do",
                            onClick = { showStatusDropdown = true }
                        )
                        DropdownMenu(
                            expanded = showStatusDropdown,
                            onDismissRequest = { showStatusDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("To Do") },
                                onClick = {
                                    viewModel.onStatusSelected(TaskStatus.TODO)
                                    showStatusDropdown = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Completed") },
                                onClick = {
                                    viewModel.onStatusSelected(TaskStatus.COMPLETED)
                                    showStatusDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save CTA Button (disabled when title is empty per PRD 9)
            Button(
                onClick = viewModel::saveTask,
                enabled = uiState.canSave,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentSkyBlue,
                    contentColor = OnAccentSkyBlue,
                    disabledContainerColor = AccentSkyBlue.copy(alpha = 0.35f),
                    disabledContentColor = OnAccentSkyBlue.copy(alpha = 0.5f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (uiState.canSave) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (uiState.isEditMode) "Simpan Perubahan" else "Save",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FormSelectPill(
    text: String,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            if (trailingAction != null) {
                trailingAction()
            } else {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
