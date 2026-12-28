package com.heruteguhapriyant.tasky.ui.tasklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heruteguhapriyant.tasky.domain.model.Category
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import com.heruteguhapriyant.tasky.domain.repository.CategoryRepository
import com.heruteguhapriyant.tasky.domain.repository.TaskRepository
import com.heruteguhapriyant.tasky.domain.repository.TaskStatusFilter
import com.heruteguhapriyant.tasky.domain.util.TaskRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskListUiState(
    val overdueTasks: List<Task> = emptyList(),
    val pendingTasks: List<Task> = emptyList(),
    val completedTasks: List<Task> = emptyList(),
    val totalTaskCount: Int = 0,
    val categories: List<Category> = emptyList(),
    val categoriesMap: Map<Int, Category> = emptyMap(),
    val selectedFilter: TaskStatusFilter = TaskStatusFilter.ALL,
    val selectedCategoryId: Int? = null,
    val searchQuery: String = "",
    val isLoading: Boolean = false
)

sealed class TaskListUiEvent {
    data class ShowSnackbar(val message: String) : TaskListUiEvent()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(TaskStatusFilter.ALL)
    private val _selectedCategoryId = MutableStateFlow<Int?>(null)
    private val _searchQuery = MutableStateFlow("")

    private val _eventFlow = MutableSharedFlow<TaskListUiEvent>()
    val eventFlow: SharedFlow<TaskListUiEvent> = _eventFlow.asSharedFlow()

    private val filterParams = combine(
        _selectedFilter,
        _selectedCategoryId,
        _searchQuery
    ) { filter, categoryId, query ->
        Triple(filter, categoryId, query)
    }

    private val filteredTasksFlow = filterParams.flatMapLatest { (filter, categoryId, query) ->
        taskRepository.getTasksByFilter(
            statusFilter = filter,
            categoryId = categoryId,
            searchQuery = query
        )
    }

    val uiState: StateFlow<TaskListUiState> = combine(
        filteredTasksFlow,
        taskRepository.getTasks(),
        categoryRepository.getCategories(),
        filterParams
    ) { filteredTasks, allTasks, categories, (filter, categoryId, query) ->
        val categoriesMap = categories.associateBy { it.id }
        val now = System.currentTimeMillis()

        val overdue = filteredTasks.filter {
            it.status != TaskStatus.COMPLETED && TaskRules.isOverdue(it.dueDate, it.hasDueTime, now)
        }
        val pending = filteredTasks.filter {
            it.status != TaskStatus.COMPLETED && !TaskRules.isOverdue(it.dueDate, it.hasDueTime, now)
        }
        val completed = filteredTasks.filter {
            it.status == TaskStatus.COMPLETED
        }

        TaskListUiState(
            overdueTasks = overdue,
            pendingTasks = pending,
            completedTasks = completed,
            totalTaskCount = allTasks.size,
            categories = categories,
            categoriesMap = categoriesMap,
            selectedFilter = filter,
            selectedCategoryId = categoryId,
            searchQuery = query,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskListUiState(isLoading = true)
    )

    fun onFilterSelected(filter: TaskStatusFilter) {
        _selectedFilter.value = filter
    }

    fun onCategoryFilterSelected(categoryId: Int?) {
        _selectedCategoryId.value = if (_selectedCategoryId.value == categoryId) null else categoryId
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun toggleTaskCompletion(taskId: Int) {
        viewModelScope.launch {
            try {
                val result = taskRepository.toggleTaskCompleted(taskId)
                if (result.isFailure) {
                    _eventFlow.emit(
                        TaskListUiEvent.ShowSnackbar(
                            result.exceptionOrNull()?.message ?: "Gagal memperbarui status tugas"
                        )
                    )
                }
            } catch (e: Exception) {
                _eventFlow.emit(TaskListUiEvent.ShowSnackbar("Terjadi kesalahan: ${e.message}"))
            }
        }
    }
}
