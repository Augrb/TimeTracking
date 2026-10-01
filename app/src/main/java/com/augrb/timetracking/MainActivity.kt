package com.augrb.timetracking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import com.augrb.timetracking.data.local.AppDatabase
import com.augrb.timetracking.data.repository.TimeEntryRepository
import com.augrb.timetracking.ui.screens.MainScreen
import com.augrb.timetracking.ui.theme.TimeTrackingTheme
import com.augrb.timetracking.ui.viewmodel.AppThemeMode
import com.augrb.timetracking.ui.viewmodel.TimeTrackerViewModel
import com.augrb.timetracking.ui.viewmodel.TimeTrackerViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Dependency Injection / Initialisierung der Daten- und View-Ebene
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = TimeEntryRepository(database.timeEntryDao())
        val viewModelFactory = TimeTrackerViewModelFactory(repository, applicationContext)
        val viewModel: TimeTrackerViewModel by viewModels { viewModelFactory }

        setContent {
            val darkTheme = when (viewModel.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            TimeTrackingTheme(darkTheme = darkTheme) {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}