package com.augrb.timetracking.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.augrb.timetracking.ui.viewmodel.TimeTrackerViewModel
import com.augrb.timetracking.util.DateTimeUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

data class CalendarWeekKey(
    val year: Int,
    val weekNumber: Int,
    val startDate: LocalDate,
    val endDate: LocalDate
) : Comparable<CalendarWeekKey> {
    override fun compareTo(other: CalendarWeekKey): Int {
        val yearCompare = other.year.compareTo(this.year)
        if (yearCompare != 0) return yearCompare
        return other.weekNumber.compareTo(this.weekNumber)
    }
}

@Composable
fun WeeklyViewScreen(viewModel: TimeTrackerViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedEntryForEdit by remember { mutableStateOf<TimeEntry?>(null) }
    var expandedWeeks by remember { mutableStateOf(setOf<CalendarWeekKey>()) }

    // Einträge nach Kalenderwoche gruppieren und absteigend sortieren
    val groupedByWeek = remember(uiState.recentEntries) {
        uiState.recentEntries
            .groupBy { getCalendarWeekKey(it.date) }
            .toSortedMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Wochenübersicht",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (groupedByWeek.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Keine gespeicherten Zeiteinträge vorhanden.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(groupedByWeek.keys.toList()) { weekKey ->
                    val entriesForWeek = groupedByWeek[weekKey] ?: emptyList()
                    val isExpanded = expandedWeeks.contains(weekKey)

                    WeekSection(
                        weekKey = weekKey,
                        entries = entriesForWeek,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedWeeks = if (isExpanded) {
                                expandedWeeks - weekKey
                            } else {
                                expandedWeeks + weekKey
                            }
                        },
                        onEntryClick = { entry ->
                            selectedEntryForEdit = entry
                        }
                    )
                }
            }
        }
    }

    // Bearbeitungs-Dialog für ausgewählten Eintrag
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

@Composable
private fun WeekSection(
    weekKey: CalendarWeekKey,
    entries: List<TimeEntry>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEntryClick: (TimeEntry) -> Unit
) {
    val totalMinutes = remember(entries) { entries.sumOf { it.workMinutes } }
    val workDaysCount = remember(entries) { entries.count { !it.isSickDay && !it.isVacationDay } }
    val sickDaysCount = remember(entries) { entries.count { it.isSickDay } }
    val vacationDaysCount = remember(entries) { entries.count { it.isVacationDay } }

    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("dd.MM.", Locale.GERMAN) }

    val weekTitle = remember(weekKey) {
        val startStr = weekKey.startDate.format(shortDateFormatter)
        val endStr = weekKey.endDate.format(DateTimeUtils.DATE_FORMATTER_GERMAN)
        String.format(Locale.GERMAN, "KW %02d (%s - %s)", weekKey.weekNumber, startStr, endStr)
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header der Wochenkarte
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = weekTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$workDaysCount ${if (workDaysCount == 1) "Arbeitstag" else "Arbeitstage"}" +
                                (if (vacationDaysCount > 0) " • $vacationDaysCount ${if (vacationDaysCount == 1) "Urlaubstag" else "Urlaubstage"}" else "") +
                                (if (sickDaysCount > 0) " • $sickDaysCount ${if (sickDaysCount == 1) "Krankheitstag" else "Krankheitstage"}" else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Gesamtarbeitszeit: ${DateTimeUtils.formatMinutes(totalMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                TextButton(onClick = onToggleExpand) {
                    Text(if (isExpanded) "Einklappen ▲" else "Anzeigen ▼")
                }
            }

            // Ausklappbare Liste der minimalistischen Tage
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))

                    entries.sortedByDescending { it.date }.forEach { entry ->
                        MinimalEntryRow(
                            entry = entry,
                            onClick = { onEntryClick(entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalEntryRow(
    entry: TimeEntry,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = entry.date.format(DateTimeUtils.DAY_DATE_FORMATTER_GERMAN),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            if (entry.isSickDay) {
                Text(
                    text = "Krankheitstag",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            } else if (entry.isVacationDay) {
                Text(
                    text = "Urlaubstag",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                Text(
                    text = DateTimeUtils.formatMinutes(entry.workMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun getCalendarWeekKey(date: LocalDate): CalendarWeekKey {
    val weekFields = WeekFields.of(Locale.GERMAN)
    val weekNumber = date.get(weekFields.weekOfWeekBasedYear())
    val weekYear = date.get(weekFields.weekBasedYear())
    val startDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val endDate = date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    return CalendarWeekKey(weekYear, weekNumber, startDate, endDate)
}