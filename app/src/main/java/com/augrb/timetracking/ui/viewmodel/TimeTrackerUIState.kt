package com.augrb.timetracking.ui.viewmodel

import com.augrb.timetracking.data.local.TimeEntry

data class TimeTrackerUIState(
    val recentEntries: List<TimeEntry> = emptyList(),
    val weeklyMinutes: Int = 0,
    val monthlyMinutes: Int = 0,
    val isLoading: Boolean = false
)