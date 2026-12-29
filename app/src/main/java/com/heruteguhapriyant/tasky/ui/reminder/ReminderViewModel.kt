package com.heruteguhapriyant.tasky.ui.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heruteguhapriyant.tasky.domain.model.Reminder
import com.heruteguhapriyant.tasky.domain.model.RepeatType
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import com.heruteguhapriyant.tasky.domain.repository.ReminderRepository
import com.heruteguhapriyant.tasky.domain.repository.SettingsRepository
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

data class ReminderUiState(
    val globalEnabled: Boolean = true,
    val defaultHour: Int = 9,
    val defaultMinute: Int = 0,
    val defaultRepeat: RepeatType = RepeatType.DAILY,
    val reminders: List<Reminder> = emptyList(),
    val activeTasks: List<Task> = emptyList(),
    val editingReminder: Reminder? = null,
    val showAddDialog: Boolean = false,
    val showDefaultRepeatDialog: Boolean = false,
    val isLoading: Boolean = true
)

sealed class ReminderUiEvent {
    data class ShowSnackbar(val message: String) : ReminderUiEvent()
}

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _editingReminder = MutableStateFlow<Reminder?>(null)
    private val _showAddDialog = MutableStateFlow(false)
    private val _showDefaultRepeatDialog = MutableStateFlow(false)

    private val _eventFlow = MutableSharedFlow<ReminderUiEvent>()
    val eventFlow: SharedFlow<ReminderUiEvent> = _eventFlow.asSharedFlow()

    private val settingsFlow = combine(
        settingsRepository.isRemindersEnabled(),
        settingsRepository.getDefaultReminderTime(),
        settingsRepository.getDefaultReminderRepeat()
    ) { enabled, time, repeat ->
        Triple(enabled, time, repeat)
    }

    private val dialogFlow = combine(
        _editingReminder,
        _showAddDialog,
        _showDefaultRepeatDialog
    ) { editing, showAdd, showRepeat ->
        Triple(editing, showAdd, showRepeat)
    }

    val uiState: StateFlow<ReminderUiState> = combine(
        settingsFlow,
        reminderRepository.getReminders(),
        taskRepository.getTasks(status = TaskStatus.TODO),
        dialogFlow
    ) { (globalEnabled, defaultTime, defaultRepeat), reminders, tasks, (editing, showAdd, showRepeat) ->
        ReminderUiState(
            globalEnabled = globalEnabled,
            defaultHour = defaultTime.first,
            defaultMinute = defaultTime.second,
            defaultRepeat = defaultRepeat,
            reminders = reminders,
            activeTasks = tasks,
            editingReminder = editing,
            showAddDialog = showAdd,
            showDefaultRepeatDialog = showRepeat,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReminderUiState(isLoading = true)
    )

    fun onToggleGlobalEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRemindersEnabled(enabled)
            reminderRepository.syncAllSchedules(enabled)
            _eventFlow.emit(
                ReminderUiEvent.ShowSnackbar(
                    if (enabled) "Pengingat diaktifkan" else "Semua pengingat dinonaktifkan"
                )
            )
        }
    }

    fun onDefaultTimeChanged(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultReminderTime(hour, minute)
        }
    }

    fun onOpenDefaultRepeatDialog() {
        _showDefaultRepeatDialog.value = true
    }

    fun onDismissDefaultRepeatDialog() {
        _showDefaultRepeatDialog.value = false
    }

    fun onDefaultRepeatSelected(repeatType: RepeatType) {
        _showDefaultRepeatDialog.value = false
        viewModelScope.launch {
            settingsRepository.setDefaultReminderRepeat(repeatType)
        }
    }

    fun onAddReminderClicked() {
        _editingReminder.value = null
        _showAddDialog.value = true
    }

    fun onEditReminderClicked(reminder: Reminder) {
        _editingReminder.value = reminder
        _showAddDialog.value = true
    }

    fun onDismissReminderDialog() {
        _showAddDialog.value = false
        _editingReminder.value = null
    }

    fun saveReminder(
        title: String,
        taskId: Int?,
        hour: Int,
        minute: Int,
        repeatType: RepeatType,
        repeatDays: String
    ) {
        val editing = _editingReminder.value
        val reminder = Reminder(
            id = editing?.id ?: 0,
            taskId = taskId,
            title = title,
            hour = hour,
            minute = minute,
            repeatType = repeatType,
            repeatDays = repeatDays,
            isEnabled = editing?.isEnabled ?: true,
            createdAt = editing?.createdAt ?: System.currentTimeMillis()
        )
        viewModelScope.launch {
            val result = reminderRepository.saveReminder(reminder)
            if (result.isSuccess) {
                _showAddDialog.value = false
                _editingReminder.value = null
                _eventFlow.emit(
                    ReminderUiEvent.ShowSnackbar(
                        if (editing == null) "Pengingat ditambahkan" else "Pengingat diperbarui"
                    )
                )
            } else {
                _eventFlow.emit(
                    ReminderUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal menyimpan pengingat"
                    )
                )
            }
        }
    }

    fun onToggleReminderEnabled(reminderId: Int, enabled: Boolean) {
        viewModelScope.launch {
            val result = reminderRepository.toggleReminderEnabled(reminderId, enabled)
            if (result.isFailure) {
                _eventFlow.emit(
                    ReminderUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal mengubah status pengingat"
                    )
                )
            }
        }
    }

    fun deleteReminder(reminderId: Int) {
        viewModelScope.launch {
            val result = reminderRepository.deleteReminder(reminderId)
            if (result.isSuccess) {
                _showAddDialog.value = false
                _editingReminder.value = null
                _eventFlow.emit(ReminderUiEvent.ShowSnackbar("Pengingat dihapus"))
            } else {
                _eventFlow.emit(
                    ReminderUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal menghapus pengingat"
                    )
                )
            }
        }
    }
}

