package com.example.pharmatrack.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pharmatrack.screens.superadmin.*
import com.example.pharmatrack.ui.theme.PharmaTrackTheme
import com.example.pharmatrack.view.components.PharmaTrackShell
import com.example.pharmatrack.viewModel.*

/**
 * Admin Overview Activity - Main dashboard for SuperAdmin module
 */
class AdminOverviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "SuperAdmin",
                    title = "Admin Dashboard"
                ) {
                    val dashboardViewModel: SuperAdminDashboardViewModel = viewModel()
                    AdminOverviewScreen(
                        viewModel = dashboardViewModel,
                        onNavigateToUsers = {
                            startActivity(android.content.Intent(this@AdminOverviewActivity, UserManagementActivity::class.java))
                        },
                        onNavigateToActivityLogs = {
                            startActivity(android.content.Intent(this@AdminOverviewActivity, ActivityLogsActivity::class.java))
                        },
                        onNavigateToSettings = {
                            startActivity(android.content.Intent(this@AdminOverviewActivity, SystemSettingsActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}

/**
 * User Management Activity
 */
class UserManagementActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "SuperAdmin",
                    title = "User Management"
                ) {
                    val userViewModel: UserManagementViewModel = viewModel()
                    UserManagementScreen(
                        viewModel = userViewModel,
                        onNavigateBack = { finish() }
                    )
                }
            }
        }
    }
}

/**
 * Activity Logs Activity
 */
class ActivityLogsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "SuperAdmin",
                    title = "Activity Logs"
                ) {
                    val activityViewModel: ActivityViewModel = viewModel()
                    ActivityLogScreen(
                        viewModel = activityViewModel,
                        onNavigateBack = { finish() }
                    )
                }
            }
        }
    }
}

/**
 * System Settings Activity
 */
class SystemSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent.getStringExtra("action")
        setContent {
            PharmaTrackTheme {
                PharmaTrackShell(
                    currentRoute = "SuperAdmin",
                    title = "System Settings"
                ) {
                    val settingsViewModel: SettingsViewModel = viewModel()
                    
                    // If action is "backup", trigger backup on load
                    if (action == "backup") {
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            settingsViewModel.triggerBackup { _, _ -> }
                        }
                    }
                    
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onNavigateBack = { finish() }
                    )
                }
            }
        }
    }
}
