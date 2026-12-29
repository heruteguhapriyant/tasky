package com.heruteguhapriyant.tasky.ui.productivity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.GoalWithProgress
import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.ProjectWithProgress
import com.heruteguhapriyant.tasky.domain.repository.GoalRepository
import com.heruteguhapriyant.tasky.domain.repository.ProjectRepository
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

enum class ProductivityTab {
    GOALS,
    PROJECT,
    CALENDAR
}

data class ProductivityUiState(
    val selectedTab: ProductivityTab = ProductivityTab.GOALS,
    val goals: List<GoalWithProgress> = emptyList(),
    val projects: List<ProjectWithProgress> = emptyList(),
    val showGoalDialog: Boolean = false,
    val showProjectDialog: Boolean = false,
    val isLoading: Boolean = true
)

sealed class ProductivityUiEvent {
    data class ShowSnackbar(val message: String) : ProductivityUiEvent()
}

@HiltViewModel
class ProductivityViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val projectRepository: ProjectRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(ProductivityTab.GOALS)
    private val _showGoalDialog = MutableStateFlow(false)
    private val _showProjectDialog = MutableStateFlow(false)

    private val _eventFlow = MutableSharedFlow<ProductivityUiEvent>()
    val eventFlow: SharedFlow<ProductivityUiEvent> = _eventFlow.asSharedFlow()

    val uiState: StateFlow<ProductivityUiState> = combine(
        _selectedTab,
        goalRepository.getGoalsWithProgress(),
        projectRepository.getProjectsWithProgress(),
        _showGoalDialog,
        _showProjectDialog
    ) { tab, goals, projects, showGoal, showProject ->
        ProductivityUiState(
            selectedTab = tab,
            goals = goals,
            projects = projects,
            showGoalDialog = showGoal,
            showProjectDialog = showProject,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProductivityUiState(isLoading = true)
    )

    fun onTabSelected(tab: ProductivityTab) {
        _selectedTab.value = tab
    }

    fun onOpenGoalDialog() {
        _showGoalDialog.value = true
    }

    fun onDismissGoalDialog() {
        _showGoalDialog.value = false
    }

    fun onOpenProjectDialog() {
        _showProjectDialog.value = true
    }

    fun onDismissProjectDialog() {
        _showProjectDialog.value = false
    }

    fun addGoal(title: String, description: String?, targetDate: Long?) {
        viewModelScope.launch {
            val result = goalRepository.saveGoal(
                Goal(
                    title = title,
                    description = description,
                    targetDate = targetDate
                )
            )
            if (result.isSuccess) {
                _showGoalDialog.value = false
                _eventFlow.emit(ProductivityUiEvent.ShowSnackbar("Goal berhasil ditambahkan"))
            } else {
                _eventFlow.emit(
                    ProductivityUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal menambahkan goal"
                    )
                )
            }
        }
    }

    fun addProject(name: String, description: String?, goalId: Int?) {
        viewModelScope.launch {
            val result = projectRepository.saveProject(
                Project(
                    name = name,
                    description = description,
                    goalId = goalId
                )
            )
            if (result.isSuccess) {
                _showProjectDialog.value = false
                _eventFlow.emit(ProductivityUiEvent.ShowSnackbar("Project berhasil ditambahkan"))
            } else {
                _eventFlow.emit(
                    ProductivityUiEvent.ShowSnackbar(
                        result.exceptionOrNull()?.message ?: "Gagal menambahkan project"
                    )
                )
            }
        }
    }
}

