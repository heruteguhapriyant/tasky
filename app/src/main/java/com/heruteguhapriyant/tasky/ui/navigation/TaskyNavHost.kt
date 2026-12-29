package com.heruteguhapriyant.tasky.ui.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.heruteguhapriyant.tasky.ui.category.CategoryManagementScreen
import com.heruteguhapriyant.tasky.ui.dashboard.DashboardScreen
import com.heruteguhapriyant.tasky.ui.more.MoreScreen
import com.heruteguhapriyant.tasky.ui.onboarding.OnboardingScreen
import com.heruteguhapriyant.tasky.ui.productivity.CalendarTabContent
import com.heruteguhapriyant.tasky.ui.productivity.GoalDetailScreen
import com.heruteguhapriyant.tasky.ui.productivity.ProductivityScreen
import com.heruteguhapriyant.tasky.ui.productivity.ProjectDetailScreen
import com.heruteguhapriyant.tasky.ui.reminder.ReminderScreen
import com.heruteguhapriyant.tasky.ui.settings.SettingsScreen
import com.heruteguhapriyant.tasky.ui.splash.SplashScreen
import com.heruteguhapriyant.tasky.ui.taskdetail.TaskDetailScreen
import com.heruteguhapriyant.tasky.ui.taskform.TaskFormScreen
import com.heruteguhapriyant.tasky.ui.tasklist.TaskListScreen
import kotlinx.coroutines.launch

@Composable
fun TaskyApp(
    navController: NavHostController = rememberNavController(),
    onRestoreDeletedTask: suspend () -> Result<Unit> = { Result.success(Unit) },
    onExitApp: () -> Unit = {}
) {
    val appSnackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var lastBackPressedAt by remember { mutableLongStateOf(0L) }
    var showExitDialog by remember { mutableStateOf(false) }

    // Double-back on Home (Dashboard) opens exit confirmation popup
    BackHandler(enabled = currentRoute == Screen.Dashboard.route) {
        val now = System.currentTimeMillis()
        if (now - lastBackPressedAt <= 2000L) {
            lastBackPressedAt = 0L
            showExitDialog = true
        } else {
            lastBackPressedAt = now
            Toast.makeText(context, "Tekan sekali lagi untuk keluar", Toast.LENGTH_SHORT).show()
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = {
                Text(
                    text = "Keluar dari Tasky?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Apakah Anda ingin keluar dari aplikasi? Semua tugas dan data Anda sudah tersimpan aman secara lokal.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onExitApp()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Ya, Keluar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Tidak")
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(appSnackbarHostState) },
        bottomBar = {
            TaskyBottomNavBar(navController = navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Splash Screen
            composable(Screen.Splash.route) {
                SplashScreen(
                    onNavigateToOnboarding = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToDashboard = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            // Onboarding Screen
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onFinishOnboarding = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            // Dashboard Screen
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    onNavigateToTaskDetail = { taskId ->
                        navController.navigate(Screen.TaskDetail.createRoute(taskId))
                    }
                )
            }

            // Task List Screen
            composable(Screen.TaskList.route) {
                TaskListScreen(
                    onNavigateToCreateTask = {
                        navController.navigate(Screen.CreateTask.route)
                    },
                    onNavigateToTaskDetail = { taskId ->
                        navController.navigate(Screen.TaskDetail.createRoute(taskId))
                    }
                )
            }

            // More Screen
            composable(Screen.More.route) {
                MoreScreen(
                    onNavigateToProductivity = {
                        navController.navigate(Screen.Productivity.route)
                    },
                    onNavigateToCategories = {
                        navController.navigate(Screen.CategoryManagement.route)
                    },
                    onNavigateToReminders = {
                        navController.navigate(Screen.Reminders.route)
                    },
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onExitAppClicked = {
                        showExitDialog = true
                    }
                )
            }

            // Create Task Screen
            composable(Screen.CreateTask.route) {
                TaskFormScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Edit Task Screen
            composable(
                route = Screen.EditTask.route,
                arguments = listOf(navArgument("taskId") { type = NavType.StringType })
            ) {
                TaskFormScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Task Detail Screen
            composable(
                route = Screen.TaskDetail.route,
                arguments = listOf(navArgument("taskId") { type = NavType.StringType })
            ) {
                TaskDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEditTask = { taskId ->
                        navController.navigate(Screen.EditTask.createRoute(taskId))
                    },
                    onTaskDeleted = { deletedTitle ->
                        navController.popBackStack()
                        coroutineScope.launch {
                            appSnackbarHostState.currentSnackbarData?.dismiss()
                            val result = appSnackbarHostState.showSnackbar(
                                message = "Tugas \"$deletedTitle\" dihapus",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Long
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                val restoreResult = onRestoreDeletedTask()
                                if (restoreResult.isFailure) {
                                    appSnackbarHostState.showSnackbar(
                                        restoreResult.exceptionOrNull()?.message
                                            ?: "Gagal membatalkan penghapusan"
                                    )
                                }
                            }
                        }
                    }
                )
            }

            // Category Management Screen
            composable(Screen.CategoryManagement.route) {
                CategoryManagementScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Reminder Screen
            composable(Screen.Reminders.route) {
                ReminderScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Productivity Screen (Goals, Project, Calendar)
            composable(Screen.Productivity.route) {
                ProductivityScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToGoalDetail = { goalId ->
                        navController.navigate(Screen.GoalDetail.createRoute(goalId))
                    },
                    onNavigateToProjectDetail = { projectId ->
                        navController.navigate(Screen.ProjectDetail.createRoute(projectId))
                    },
                    calendarTabContent = {
                        CalendarTabContent(
                            onNavigateToTaskDetail = { taskId ->
                                navController.navigate(Screen.TaskDetail.createRoute(taskId))
                            }
                        )
                    }
                )
            }

            // Goal Detail Screen
            composable(
                route = Screen.GoalDetail.route,
                arguments = listOf(navArgument("goalId") { type = NavType.StringType })
            ) {
                GoalDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToTaskDetail = { taskId ->
                        navController.navigate(Screen.TaskDetail.createRoute(taskId))
                    }
                )
            }

            // Project Detail Screen
            composable(
                route = Screen.ProjectDetail.route,
                arguments = listOf(navArgument("projectId") { type = NavType.StringType })
            ) {
                ProjectDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToTaskDetail = { taskId ->
                        navController.navigate(Screen.TaskDetail.createRoute(taskId))
                    }
                )
            }

            // Settings Screen
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
