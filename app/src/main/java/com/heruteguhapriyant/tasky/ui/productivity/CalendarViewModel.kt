package com.heruteguhapriyant.tasky.ui.productivity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heruteguhapriyant.tasky.domain.model.Category
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.repository.CategoryRepository
import com.heruteguhapriyant.tasky.domain.repository.TaskRepository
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val tasksByDate: Map<LocalDate, List<Task>> = emptyMap(),
    val selectedDateTasks: List<Task> = emptyList(),
    val categoriesMap: Map<Int, Category> = emptyMap()
)

sealed class CalendarUiEvent {
    data class ShowSnackbar(val message: String) : CalendarUiEvent()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDate = MutableStateFlow(LocalDate.now())

    private val _eventFlow = MutableSharedFlow<CalendarUiEvent>()
    val eventFlow: SharedFlow<CalendarUiEvent> = _eventFlow.asSharedFlow()

    private val monthTasksFlow = _currentMonth.flatMapLatest { month ->
        val zone = ZoneId.systemDefault()
        val startMillis = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = month.atEndOfMonth().atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
        taskRepository.getTasksByDueDateRange(startMillis, endMillis)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        _currentMonth,
        _selectedDate,
        monthTasksFlow,
        categoryRepository.getCategories()
    ) { month, selectedDate, monthTasks, categories ->
        val zone = ZoneId.systemDefault()
        val grouped = monthTasks
            .filter { it.dueDate != null }
            .groupBy { task ->
                Instant.ofEpochMilli(task.dueDate!!).atZone(zone).toLocalDate()
            }

        CalendarUiState(
            currentMonth = month,
            selectedDate = selectedDate,
            tasksByDate = grouped,
            selectedDateTasks = grouped[selectedDate].orEmpty(),
            categoriesMap = categories.associateBy { it.id }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState()
    )

    fun onPreviousMonth() {
        val nextMonth = _currentMonth.value.minusMonths(1)
        _currentMonth.value = nextMonth
        _selectedDate.value = nextMonth.atDay(1)
    }

    fun onNextMonth() {
        val nextMonth = _currentMonth.value.plusMonths(1)
        _currentMonth.value = nextMonth
        _selectedDate.value = nextMonth.atDay(1)
    }

    fun onJumpToToday() {
        val today = LocalDate.now()
        _currentMonth.value = YearMonth.from(today)
        _selectedDate.value = today
    }

    fun onDateSelected(date: LocalDate) {
        _selectedDate.value = date
        val targetMonth = YearMonth.from(date)
        if (targetMonth != _currentMonth.value) {
            _currentMonth.value = targetMonth
        }
    }

    fun toggleTaskCompleted(taskId: Int) {
        viewModelScope.launch {
            val result = taskRepository.toggleTaskCompleted(taskId)
            if (result.isFailure) {
                _eventFlow.emit(
                    CalendarUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal memperbarui status tugas"
                    )
                )
            }
        }
    }
}

