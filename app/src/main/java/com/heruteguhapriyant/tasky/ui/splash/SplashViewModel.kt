package com.heruteguhapriyant.tasky.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heruteguhapriyant.tasky.domain.repository.CategoryRepository
import com.heruteguhapriyant.tasky.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SplashDestination {
    data object Loading : SplashDestination()
    data object Onboarding : SplashDestination()
    data object Dashboard : SplashDestination()
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination>(SplashDestination.Loading)
    val destination: StateFlow<SplashDestination> = _destination.asStateFlow()

    init {
        initializeAndNavigate()
    }

    private fun initializeAndNavigate() {
        viewModelScope.launch {
            // Ensure Room DB is initialized and default categories are seeded during splash
            categoryRepository.ensureDefaultCategoriesSeeded()
            delay(800)
            val isCompleted = settingsRepository.isOnboardingCompleted().first()
            _destination.value = if (isCompleted) {
                SplashDestination.Dashboard
            } else {
                SplashDestination.Onboarding
            }
        }
    }
}
