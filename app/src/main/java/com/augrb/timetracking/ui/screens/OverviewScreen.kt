package com.augrb.timetracking.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.augrb.timetracking.data.local.TimeEntry
import com.augrb.timetracking.ui.components.EditEntryDialog
import com.augrb.timetracking.ui.components.SummaryCard
import com.augrb.timetracking.ui.components.TimeEntryItem
import com.augrb.timetracking.ui.viewmodel.TimeTrackerViewModel
import com.augrb.timetracking.util.DateTimeUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

@Composable
fun OverviewScreen(viewModel: TimeTrackerViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedEntryForEdit by remember { mutableStateOf<TimeEntry?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Übersicht",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Dashboard Cards (Woche & Monat)
        val formattedTarget = String.format(java.util.Locale.GERMAN, "%.2f Std.", viewModel.weeklyTargetHours)
        val dailyTargetMinutes = if (viewModel.workDaysPerWeek > 0) {
            ((viewModel.weeklyTargetHours / viewModel.workDaysPerWeek) * 60).roundToInt()
        } else {
            0
        }

        val startOfWeek = remember { LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
        val endOfWeek = remember { LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)) }

        val currentWeekEntries = remember(uiState.recentEntries) {
            uiState.recentEntries.filter { it.date in startOfWeek..endOfWeek }
        }

        val effectiveWeeklyMinutes = remember(currentWeekEntries, dailyTargetMinutes) {
            currentWeekEntries.sumOf { entry ->
                if (entry.isSickDay || entry.isVacationDay) {
                    dailyTargetMinutes
                } else {
                    entry.workMinutes
                }
            }
        }

        val targetMinutes = (viewModel.weeklyTargetHours * 60).roundToInt()
        val diffMinutes = effectiveWeeklyMinutes - targetMinutes
        val diffFormatted = DateTimeUtils.formatDifferenceMinutes(diffMinutes)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SummaryCard(
                title = "Diese Woche",
                value = DateTimeUtils.formatMinutes(uiState.weeklyMinutes),
                subtitle = "Soll: $formattedTarget",
                diffText = if (diffMinutes >= 0) "Plusstunden: $diffFormatted" else "Minusstunden: $diffFormatted",
                diffIsPositive = diffMinutes >= 0,
                modifier = Modifier.weight(1f)
            )
            SummaryCard(
                title = "Diesen Monat",
                value = DateTimeUtils.formatMinutes(uiState.monthlyMinutes),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Letzte Einträge",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (uiState.recentEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Keine gespeicherten Zeiteinträge vorhanden.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // Liste der erfassten Einträge
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.recentEntries) { entry ->
                    TimeEntryItem(
                        entry = entry,
                        onClick = { selectedEntryForEdit = entry }
                    )
                }
            }
        }
    }

    // Bearbeitungs-Dialog anzeigen, wenn ein Eintrag ausgewählt wurde
    selectedEntryForEdit?.let { entry ->
        EditEntryDialog(
            entry = entry,
            onDismiss = { selectedEntryForEdit = null },
            onCheckForOverlap = { date, start, end, isSickDay, isVacationDay ->
                viewModel.checkForOverlap(date, start, end, isSickDay = isSickDay, isVacationDay = isVacationDay, ignoreEntryId = entry.id)
            },
            onSave = { date, startTime, endTime, pauseStart, pauseEnd, note, isSickDay, isVacationDay ->
                viewModel.updateTimeEntry(
                    id = entry.id,
                    date = date,
                    startTime = startTime,
                    endTime = endTime,
                    pauseStart = pauseStart,
                    pauseEnd = pauseEnd,
                    note = note,
                    isSickDay = isSickDay,
                    isVacationDay = isVacationDay
                )
                selectedEntryForEdit = null
            },
            onDelete = {
                viewModel.deleteTimeEntry(entry)
                selectedEntryForEdit = null
            }
        )
    }
}