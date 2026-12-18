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
import java.time.YearMonth

@Composable
fun MonthlyViewScreen(viewModel: TimeTrackerViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedEntryForEdit by remember { mutableStateOf<TimeEntry?>(null) }
    var expandedMonths by remember { mutableStateOf(setOf<YearMonth>()) }

    // Einträge nach Monat (YearMonth) gruppieren und absteigend sortieren
    val groupedByMonth = remember(uiState.recentEntries) {
        uiState.recentEntries
            .groupBy { YearMonth.from(it.date) }
            .toSortedMap(compareByDescending { it })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Monatsübersicht",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (groupedByMonth.isEmpty()) {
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
                items(groupedByMonth.keys.toList()) { month ->
                    val entriesForMonth = groupedByMonth[month] ?: emptyList()
                    val isExpanded = expandedMonths.contains(month)

                    MonthSection(
                        month = month,
                        entries = entriesForMonth,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedMonths = if (isExpanded) {
                                expandedMonths - month
                            } else {
                                expandedMonths + month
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
private fun MonthSection(
    month: YearMonth,
    entries: List<TimeEntry>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEntryClick: (TimeEntry) -> Unit
) {
    val totalMinutes = remember(entries) { entries.sumOf { it.workMinutes } }
    val workDaysCount = remember(entries) { entries.count { !it.isSickDay && !it.isVacationDay } }
    val sickDaysCount = remember(entries) { entries.count { it.isSickDay } }
    val vacationDaysCount = remember(entries) { entries.count { it.isVacationDay } }

    val monthTitle = remember(month) {
        month.format(DateTimeUtils.MONTH_YEAR_FORMATTER_GERMAN)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header der Monatskarte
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
                        text = monthTitle,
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

                    entries.sortedBy { it.date }.forEach { entry ->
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
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.date.format(DateTimeUtils.DAY_DATE_FORMATTER_GERMAN),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                if (!entry.note.isNullOrBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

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