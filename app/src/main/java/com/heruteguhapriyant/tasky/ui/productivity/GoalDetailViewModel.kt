package com.heruteguhapriyant.tasky.ui.productivity

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heruteguhapriyant.tasky.domain.model.Category
import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import com.heruteguhapriyant.tasky.domain.repository.CategoryRepository
import com.heruteguhapriyant.tasky.domain.repository.GoalRepository
import com.heruteguhapriyant.tasky.domain.repository.ProjectRepository
import com.heruteguhapriyant.tasky.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GoalDetailUiState(
    val goal: Goal? = null,
    val tasks: List<Task> = emptyList(),
    val linkedProjects: List<Project> = emptyList(),
    val categoriesMap: Map<Int, Category> = emptyMap(),
    val showEditDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isLoading: Boolean = true
) {
    val totalTasks: Int get() = tasks.size
    val completedTasks: Int get() = tasks.count { it.status == TaskStatus.COMPLETED }
    val progressFraction: Float get() = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks.toFloat()
    val progressPercent: Int get() = (progressFraction * 100).toInt()
}

sealed class GoalDetailUiEvent {
    data object Deleted : GoalDetailUiEvent()
    data class ShowSnackbar(val message: String) : GoalDetailUiEvent()
}

@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val goalId: Int = checkNotNull(savedStateHandle.get<String>("goalId")?.toIntOrNull())

    private val _showEditDialog = MutableStateFlow(false)
    private val _showDeleteDialog = MutableStateFlow(false)

    private val _eventFlow = MutableSharedFlow<GoalDetailUiEvent>()
    val eventFlow: SharedFlow<GoalDetailUiEvent> = _eventFlow.asSharedFlow()

    private val dialogState = combine(_showEditDialog, _showDeleteDialog) { e, d -> e to d }

    val uiState: StateFlow<GoalDetailUiState> = combine(
        goalRepository.getGoalById(goalId),
        taskRepository.getTasksByGoalId(goalId),
        projectRepository.getProjectsByGoalId(goalId),
        categoryRepository.getCategories(),
        dialogState
    ) { goal, tasks, projects, categories, (showEdit, showDelete) ->
        GoalDetailUiState(
            goal = goal,
            tasks = tasks,
            linkedProjects = projects,
            categoriesMap = categories.associateBy { it.id },
            showEditDialog = showEdit,
            showDeleteDialog = showDelete,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GoalDetailUiState(isLoading = true)
    )

    fun onOpenEditDialog() { _showEditDialog.value = true }
    fun onDismissEditDialog() { _showEditDialog.value = false }
    fun onOpenDeleteDialog() { _showDeleteDialog.value = true }
    fun onDismissDeleteDialog() { _showDeleteDialog.value = false }

    fun updateGoal(title: String, description: String?, targetDate: Long?) {
        val current = uiState.value.goal ?: return
        viewModelScope.launch {
            val result = goalRepository.saveGoal(
                current.copy(title = title, description = description, targetDate = targetDate)
            )
            if (result.isSuccess) {
                _showEditDialog.value = false
                _eventFlow.emit(GoalDetailUiEvent.ShowSnackbar("Goal diperbarui"))
            } else {
                _eventFlow.emit(
                    GoalDetailUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal memperbarui goal"
                    )
                )
            }
        }
    }

    fun confirmDeleteGoal() {
        _showDeleteDialog.value = false
        viewModelScope.launch {
            val result = goalRepository.deleteGoal(goalId)
            if (result.isSuccess) {
                _eventFlow.emit(GoalDetailUiEvent.Deleted)
            } else {
                _eventFlow.emit(
                    GoalDetailUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal menghapus goal"
                    )
                )
            }
        }
    }

    fun toggleTaskCompleted(taskId: Int) {
        viewModelScope.launch {
            val result = taskRepository.toggleTaskCompleted(taskId)
            if (result.isFailure) {
                _eventFlow.emit(
                    GoalDetailUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal memperbarui tugas"
                    )
                )
            }
        }
    }
}

