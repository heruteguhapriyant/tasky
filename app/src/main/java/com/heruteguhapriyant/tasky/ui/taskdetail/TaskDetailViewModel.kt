package com.heruteguhapriyant.tasky.ui.taskdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heruteguhapriyant.tasky.domain.model.Category
import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.RecurringTask
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.repository.CategoryRepository
import com.heruteguhapriyant.tasky.domain.repository.GoalRepository
import com.heruteguhapriyant.tasky.domain.repository.ProjectRepository
import com.heruteguhapriyant.tasky.domain.repository.RecurringTaskRepository
import com.heruteguhapriyant.tasky.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskDetailUiState(
    val task: Task? = null,
    val category: Category? = null,
    val project: Project? = null,
    val goal: Goal? = null,
    val recurringTask: RecurringTask? = null,
    val isLoading: Boolean = true,
    val showDeleteDialog: Boolean = false
)

sealed class TaskDetailUiEvent {
    data class TaskDeleted(val taskTitle: String) : TaskDetailUiEvent()
    data class ShowError(val message: String) : TaskDetailUiEvent()
}

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val projectRepository: ProjectRepository,
    private val goalRepository: GoalRepository,
    private val recurringTaskRepository: RecurringTaskRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val taskId: Int = checkNotNull(savedStateHandle.get<String>("taskId")?.toIntOrNull())

    private val _uiState = MutableStateFlow(TaskDetailUiState())
    val uiState: StateFlow<TaskDetailUiState> = _uiState.asStateFlow()

    private val _eventFlow = MutableSharedFlow<TaskDetailUiEvent>()
    val eventFlow: SharedFlow<TaskDetailUiEvent> = _eventFlow.asSharedFlow()

    init {
        loadTaskDetail()
    }

    private fun loadTaskDetail() {
        viewModelScope.launch {
            combine(
                taskRepository.getTaskById(taskId),
                recurringTaskRepository.getByTaskId(taskId)
            ) { task, recurring ->
                task to recurring
            }.collect { (task, recurring) ->
                if (task != null) {
                    val category = categoryRepository.getCategoryById(task.categoryId)
                    val project = task.projectId?.let { projectRepository.getProjectByIdDirect(it) }
                    val goal = task.goalId?.let { goalRepository.getGoalByIdDirect(it) }
                    _uiState.update {
                        it.copy(
                            task = task,
                            category = category,
                            project = project,
                            goal = goal,
                            recurringTask = recurring?.takeIf { r -> r.isActive },
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(task = null, project = null, goal = null, recurringTask = null, isLoading = false)
                    }
                }
            }
        }
    }

    fun onToggleCompleted() {
        val currentTask = _uiState.value.task ?: return
        viewModelScope.launch {
            try {
                val result = taskRepository.toggleTaskCompleted(currentTask.id)
                if (result.isFailure) {
                    _eventFlow.emit(
                        TaskDetailUiEvent.ShowError(
                            result.exceptionOrNull()?.message ?: "Gagal memperbarui status tugas"
                        )
                    )
                }
            } catch (e: Exception) {
                _eventFlow.emit(TaskDetailUiEvent.ShowError("Terjadi kesalahan: ${e.message}"))
            }
        }
    }

    fun onDeleteClicked() {
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun onDismissDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun onConfirmDelete() {
        val currentTask = _uiState.value.task ?: return
        _uiState.update { it.copy(showDeleteDialog = false) }

        viewModelScope.launch {
            try {
                val result = taskRepository.deleteTask(currentTask.id)
                if (result.isSuccess) {
                    _eventFlow.emit(TaskDetailUiEvent.TaskDeleted(currentTask.title))
                } else {
                    _eventFlow.emit(
                        TaskDetailUiEvent.ShowError(
                            result.exceptionOrNull()?.message ?: "Gagal menghapus task"
                        )
                    )
                }
            } catch (e: Exception) {
                _eventFlow.emit(TaskDetailUiEvent.ShowError("Terjadi kesalahan: ${e.message}"))
            }
        }
    }
}
