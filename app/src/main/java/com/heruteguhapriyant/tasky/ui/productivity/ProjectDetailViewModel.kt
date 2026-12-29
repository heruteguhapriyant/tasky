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

data class ProjectDetailUiState(
    val project: Project? = null,
    val linkedGoal: Goal? = null,
    val availableGoals: List<Goal> = emptyList(),
    val tasks: List<Task> = emptyList(),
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

sealed class ProjectDetailUiEvent {
    data object Deleted : ProjectDetailUiEvent()
    data class ShowSnackbar(val message: String) : ProjectDetailUiEvent()
}

@HiltViewModel
class ProjectDetailViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val goalRepository: GoalRepository,
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val projectId: Int = checkNotNull(savedStateHandle.get<String>("projectId")?.toIntOrNull())

    private val _showEditDialog = MutableStateFlow(false)
    private val _showDeleteDialog = MutableStateFlow(false)

    private val _eventFlow = MutableSharedFlow<ProjectDetailUiEvent>()
    val eventFlow: SharedFlow<ProjectDetailUiEvent> = _eventFlow.asSharedFlow()

    private val dialogState = combine(_showEditDialog, _showDeleteDialog) { e, d -> e to d }

    val uiState: StateFlow<ProjectDetailUiState> = combine(
        projectRepository.getProjectById(projectId),
        goalRepository.getGoals(),
        taskRepository.getTasksByProjectId(projectId),
        categoryRepository.getCategories(),
        dialogState
    ) { project, goals, tasks, categories, (showEdit, showDelete) ->
        ProjectDetailUiState(
            project = project,
            linkedGoal = project?.goalId?.let { gid -> goals.firstOrNull { it.id == gid } },
            availableGoals = goals,
            tasks = tasks,
            categoriesMap = categories.associateBy { it.id },
            showEditDialog = showEdit,
            showDeleteDialog = showDelete,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProjectDetailUiState(isLoading = true)
    )

    fun onOpenEditDialog() { _showEditDialog.value = true }
    fun onDismissEditDialog() { _showEditDialog.value = false }
    fun onOpenDeleteDialog() { _showDeleteDialog.value = true }
    fun onDismissDeleteDialog() { _showDeleteDialog.value = false }

    fun updateProject(name: String, description: String?, goalId: Int?) {
        val current = uiState.value.project ?: return
        viewModelScope.launch {
            val result = projectRepository.saveProject(
                current.copy(name = name, description = description, goalId = goalId)
            )
            if (result.isSuccess) {
                _showEditDialog.value = false
                _eventFlow.emit(ProjectDetailUiEvent.ShowSnackbar("Project diperbarui"))
            } else {
                _eventFlow.emit(
                    ProjectDetailUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal memperbarui project"
                    )
                )
            }
        }
    }

    fun confirmDeleteProject() {
        _showDeleteDialog.value = false
        viewModelScope.launch {
            val result = projectRepository.deleteProject(projectId)
            if (result.isSuccess) {
                _eventFlow.emit(ProjectDetailUiEvent.Deleted)
            } else {
                _eventFlow.emit(
                    ProjectDetailUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal menghapus project"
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
                    ProjectDetailUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal memperbarui tugas"
                    )
                )
            }
        }
    }
}

