package com.heruteguhapriyant.tasky.ui.taskform

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heruteguhapriyant.tasky.domain.model.Category
import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.Priority
import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.RecurrenceFrequency
import com.heruteguhapriyant.tasky.domain.model.RecurringTask
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import com.heruteguhapriyant.tasky.domain.repository.CategoryRepository
import com.heruteguhapriyant.tasky.domain.repository.GoalRepository
import com.heruteguhapriyant.tasky.domain.repository.ProjectRepository
import com.heruteguhapriyant.tasky.domain.repository.RecurringTaskRepository
import com.heruteguhapriyant.tasky.domain.repository.SettingsRepository
import com.heruteguhapriyant.tasky.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class FormSnapshot(
    val title: String,
    val description: String,
    val categoryId: Int?,
    val projectId: Int?,
    val goalId: Int?,
    val priority: Priority,
    val dueDate: Long?,
    val hasDueTime: Boolean,
    val recurrenceFrequency: RecurrenceFrequency?,
    val status: TaskStatus
)

data class TaskFormUiState(
    val taskId: Int? = null,
    val isEditMode: Boolean = false,
    val title: String = "",
    val description: String = "",
    val selectedCategory: Category? = null,
    val availableCategories: List<Category> = emptyList(),
    val selectedProject: Project? = null,
    val availableProjects: List<Project> = emptyList(),
    val selectedGoal: Goal? = null,
    val availableGoals: List<Goal> = emptyList(),
    val priority: Priority = Priority.MEDIUM,
    val dueDate: Long? = null,
    val hasDueTime: Boolean = false,
    val recurrenceFrequency: RecurrenceFrequency? = null,
    val status: TaskStatus = TaskStatus.TODO,
    val titleError: String? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val showDiscardDialog: Boolean = false
) {
    val canSave: Boolean
        get() = title.trim().isNotEmpty() &&
            title.trim().length <= 100 &&
            description.length <= 1000 &&
            selectedCategory != null &&
            !isSaving
}

sealed class TaskFormUiEvent {
    data object SaveSuccess : TaskFormUiEvent()
    data object ConfirmDiscard : TaskFormUiEvent()
    data class ShowError(val message: String) : TaskFormUiEvent()
}

@HiltViewModel
class TaskFormViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val projectRepository: ProjectRepository,
    private val goalRepository: GoalRepository,
    private val settingsRepository: SettingsRepository,
    private val recurringTaskRepository: RecurringTaskRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val taskId: Int? = savedStateHandle.get<String>("taskId")?.toIntOrNull()

    private val _uiState = MutableStateFlow(
        TaskFormUiState(taskId = taskId, isEditMode = taskId != null)
    )
    val uiState: StateFlow<TaskFormUiState> = _uiState.asStateFlow()

    private val _eventFlow = MutableSharedFlow<TaskFormUiEvent>()
    val eventFlow: SharedFlow<TaskFormUiEvent> = _eventFlow.asSharedFlow()

    private var existingTask: Task? = null
    private var initialSnapshot: FormSnapshot? = null

    init {
        loadCategoriesAndTask()
    }

    private fun loadCategoriesAndTask() {
        viewModelScope.launch {
            categoryRepository.ensureDefaultCategoriesSeeded()
            val categories = categoryRepository.getCategories().firstOrNull() ?: emptyList()
            val projects = projectRepository.getProjects().firstOrNull() ?: emptyList()
            val goals = goalRepository.getGoals().firstOrNull() ?: emptyList()
            val systemCategory = categories.firstOrNull { it.isSystem } ?: categories.firstOrNull()

            if (taskId != null) {
                val loadedTask = taskRepository.getTaskByIdDirect(taskId)
                existingTask = loadedTask
                if (loadedTask != null) {
                    val matchingCategory = categories.firstOrNull { it.id == loadedTask.categoryId }
                        ?: systemCategory
                    val matchingProject = projects.firstOrNull { it.id == loadedTask.projectId }
                    val matchingGoal = goals.firstOrNull { it.id == loadedTask.goalId }
                    val existingRecurrence = recurringTaskRepository.getByTaskIdDirect(loadedTask.id)
                        ?.takeIf { it.isActive }
                    val snapshot = FormSnapshot(
                        title = loadedTask.title,
                        description = loadedTask.description ?: "",
                        categoryId = matchingCategory?.id,
                        projectId = matchingProject?.id,
                        goalId = matchingGoal?.id,
                        priority = loadedTask.priority,
                        dueDate = loadedTask.dueDate,
                        hasDueTime = loadedTask.hasDueTime,
                        recurrenceFrequency = existingRecurrence?.frequency,
                        status = loadedTask.status
                    )
                    initialSnapshot = snapshot
                    _uiState.update {
                        it.copy(
                            availableCategories = categories,
                            availableProjects = projects,
                            availableGoals = goals,
                            title = snapshot.title,
                            description = snapshot.description,
                            selectedCategory = matchingCategory,
                            selectedProject = matchingProject,
                            selectedGoal = matchingGoal,
                            priority = snapshot.priority,
                            dueDate = snapshot.dueDate,
                            hasDueTime = snapshot.hasDueTime,
                            recurrenceFrequency = snapshot.recurrenceFrequency,
                            status = snapshot.status,
                            isLoading = false,
                            hasUnsavedChanges = false
                        )
                    }
                    return@launch
                }
            }

            // Create mode: PRD 9 -> default kategori terakhir dipakai atau Other
            val lastUsedCategoryId = settingsRepository.getLastUsedCategoryId().firstOrNull()
            val defaultCategory = categories.firstOrNull { it.id == lastUsedCategoryId }
                ?: systemCategory
            val snapshot = FormSnapshot(
                title = "",
                description = "",
                categoryId = defaultCategory?.id,
                projectId = null,
                goalId = null,
                priority = Priority.MEDIUM,
                dueDate = null,
                hasDueTime = false,
                recurrenceFrequency = null,
                status = TaskStatus.TODO
            )
            initialSnapshot = snapshot
            _uiState.update {
                it.copy(
                    availableCategories = categories,
                    availableProjects = projects,
                    availableGoals = goals,
                    selectedCategory = defaultCategory,
                    isLoading = false,
                    hasUnsavedChanges = false
                )
            }
        }
    }

    private fun updateState(transform: (TaskFormUiState) -> TaskFormUiState) {
        _uiState.update { current ->
            val next = transform(current)
            val baseline = initialSnapshot
            val dirty = if (baseline == null) {
                false
            } else {
                next.title != baseline.title ||
                    next.description != baseline.description ||
                    next.selectedCategory?.id != baseline.categoryId ||
                    next.selectedProject?.id != baseline.projectId ||
                    next.selectedGoal?.id != baseline.goalId ||
                    next.priority != baseline.priority ||
                    next.dueDate != baseline.dueDate ||
                    next.hasDueTime != baseline.hasDueTime ||
                    next.recurrenceFrequency != baseline.recurrenceFrequency ||
                    next.status != baseline.status
            }
            next.copy(hasUnsavedChanges = dirty)
        }
    }

    fun onTitleChanged(newTitle: String) {
        val limited = if (newTitle.length <= 100) newTitle else newTitle.take(100)
        updateState {
            it.copy(
                title = limited,
                titleError = if (limited.trim().isEmpty()) "Judul tidak boleh kosong" else null
            )
        }
    }

    fun onDescriptionChanged(newDesc: String) {
        val limited = if (newDesc.length <= 1000) newDesc else newDesc.take(1000)
        updateState { it.copy(description = limited) }
    }

    fun onCategorySelected(category: Category) {
        updateState { it.copy(selectedCategory = category) }
    }

    fun onProjectSelected(project: Project?) {
        updateState { it.copy(selectedProject = project) }
    }

    fun onGoalSelected(goal: Goal?) {
        updateState { it.copy(selectedGoal = goal) }
    }

    fun onPrioritySelected(priority: Priority) {
        updateState { it.copy(priority = priority) }
    }

    fun onDateSelected(dateMillis: Long, preserveTime: Boolean) {
        updateState {
            it.copy(
                dueDate = dateMillis,
                hasDueTime = if (preserveTime) it.hasDueTime else false
            )
        }
    }

    fun onTimeSelected(dateTimeMillis: Long) {
        updateState {
            it.copy(
                dueDate = dateTimeMillis,
                hasDueTime = true
            )
        }
    }

    fun onClearTime() {
        updateState {
            it.copy(hasDueTime = false)
        }
    }

    fun onClearDeadline() {
        updateState {
            it.copy(dueDate = null, hasDueTime = false)
        }
    }

    fun onStatusSelected(status: TaskStatus) {
        updateState { it.copy(status = status) }
    }

    fun onRecurrenceSelected(frequency: RecurrenceFrequency?) {
        updateState { it.copy(recurrenceFrequency = frequency) }
    }

    fun onBackRequested() {
        if (_uiState.value.hasUnsavedChanges) {
            _uiState.update { it.copy(showDiscardDialog = true) }
        } else {
            viewModelScope.launch {
                _eventFlow.emit(TaskFormUiEvent.ConfirmDiscard)
            }
        }
    }

    fun onDismissDiscardDialog() {
        _uiState.update { it.copy(showDiscardDialog = false) }
    }

    fun onConfirmDiscard() {
        _uiState.update { it.copy(showDiscardDialog = false) }
        viewModelScope.launch {
            _eventFlow.emit(TaskFormUiEvent.ConfirmDiscard)
        }
    }

    fun saveTask() {
        val currentState = _uiState.value
        val trimmedTitle = currentState.title.trim()

        if (trimmedTitle.isEmpty()) {
            _uiState.update { it.copy(titleError = "Judul task wajib diisi (1-100 karakter)") }
            return
        }

        val category = currentState.selectedCategory
        if (category == null) {
            viewModelScope.launch {
                _eventFlow.emit(TaskFormUiEvent.ShowError("Kategori belum tersedia."))
            }
            return
        }

        val original = existingTask
        val taskToSave = Task(
            id = currentState.taskId ?: 0,
            title = trimmedTitle,
            description = currentState.description.trim().ifEmpty { null },
            categoryId = category.id,
            projectId = currentState.selectedProject?.id,
            goalId = currentState.selectedGoal?.id,
            status = currentState.status,
            priority = currentState.priority,
            dueDate = currentState.dueDate,
            hasDueTime = currentState.hasDueTime && currentState.dueDate != null,
            createdAt = original?.createdAt ?: System.currentTimeMillis(),
            completedAt = original?.completedAt
        )

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                val result = taskRepository.saveTask(taskToSave)
                if (result.isSuccess) {
                    val savedTaskId = result.getOrThrow().toInt()
                    val freq = currentState.recurrenceFrequency
                    if (freq != null) {
                        recurringTaskRepository.setRecurrence(
                            RecurringTask(
                                taskId = savedTaskId,
                                frequency = freq,
                                interval = 1,
                                isActive = true
                            )
                        )
                    } else {
                        recurringTaskRepository.removeRecurrenceForTask(savedTaskId)
                    }
                    settingsRepository.setLastUsedCategoryId(category.id)
                    _uiState.update { it.copy(isSaving = false, hasUnsavedChanges = false) }
                    _eventFlow.emit(TaskFormUiEvent.SaveSuccess)
                } else {
                    _uiState.update { it.copy(isSaving = false) }
                    _eventFlow.emit(
                        TaskFormUiEvent.ShowError(
                            result.exceptionOrNull()?.message ?: "Gagal menyimpan task"
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _eventFlow.emit(TaskFormUiEvent.ShowError("Terjadi kesalahan: ${e.message}"))
            }
        }
    }
}
