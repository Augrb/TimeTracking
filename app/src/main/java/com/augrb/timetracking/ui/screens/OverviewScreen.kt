package com.augrb.timetracking.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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

    // Gesamte kumulierte Differenz berechnen (Startguthaben + alle Wochenbilanzen)
    val dailyTargetMinutes = remember(viewModel.weeklyTargetHours, viewModel.workDaysPerWeek) {
        if (viewModel.workDaysPerWeek > 0) {
            ((viewModel.weeklyTargetHours / viewModel.workDaysPerWeek) * 60).roundToInt()
        } else {
            0
        }
    }

    val groupedByWeek = remember(uiState.recentEntries) {
        uiState.recentEntries.groupBy { DateTimeUtils.getCalendarWeekKey(it.date) }
    }

    val initialOvertimeMinutes = remember(viewModel.initialOvertimeHours) {
        (viewModel.initialOvertimeHours * 60).roundToInt()
    }

    val totalCumulativeDiffMinutes = remember(groupedByWeek, viewModel.weeklyTargetHours, dailyTargetMinutes, initialOvertimeMinutes) {
        val targetMinutes = (viewModel.weeklyTargetHours * 60).roundToInt()
        val sumOfWeekDiffs = groupedByWeek.values.sumOf { entriesForWeek ->
            val effectiveMinutes = entriesForWeek.sumOf { entry ->
                if (entry.isSickDay || entry.isVacationDay) dailyTargetMinutes else entry.workMinutes
            }
            effectiveMinutes - targetMinutes
        }
        initialOvertimeMinutes + sumOfWeekDiffs
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header mit Titel und Stand-Box (Stundenkonto)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Übersicht",
                style = MaterialTheme.typography.headlineMedium
            )

            if (groupedByWeek.isNotEmpty() || viewModel.initialOvertimeHours != 0.0) {
                val cumulativeFormatted = remember(totalCumulativeDiffMinutes) {
                    DateTimeUtils.formatDifferenceMinutes(totalCumulativeDiffMinutes)
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = when {
                        totalCumulativeDiffMinutes > 0 -> MaterialTheme.colorScheme.primaryContainer
                        totalCumulativeDiffMinutes < 0 -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Stundenkonto",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = cumulativeFormatted,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                totalCumulativeDiffMinutes > 0 -> MaterialTheme.colorScheme.primary
                                totalCumulativeDiffMinutes < 0 -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // Dashboard Cards (Woche & Monat)
        val formattedTarget = String.format(java.util.Locale.GERMAN, "%.2f Std.", viewModel.weeklyTargetHours)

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