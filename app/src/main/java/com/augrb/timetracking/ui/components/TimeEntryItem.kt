package com.augrb.timetracking.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.augrb.timetracking.data.local.TimeEntry
import com.augrb.timetracking.util.DateTimeUtils

@Composable
fun TimeEntryItem(
    entry: TimeEntry,
    onClick: () -> Unit = {}
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Datum
                Text(
                    text = entry.date.format(DateTimeUtils.DATE_FORMATTER_GERMAN),
                    style = MaterialTheme.typography.titleMedium
                )

                if (entry.isSickDay) {
                    Text(
                        text = "Krankheitstag",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    // Arbeitszeit (Start - Ende)
                    Text(
                        text = "Arbeitszeit: ${entry.startTime} - ${entry.endTime}",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    // Pausenzeit (Pausenstart - Pausenende und Dauer in Min.), falls Pause vorhanden
                    if (entry.pauseMinutes > 0) {
                        Text(
                            text = "Pause: ${entry.pauseStart} - ${entry.pauseEnd} (${entry.pauseMinutes} Min.)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Notiz (falls vorhanden)
                if (!entry.note.isNullOrBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            // Berechnete Netto-Arbeitszeit
            if (entry.isSickDay) {
                SuggestionChip(
                    onClick = { },
                    label = { Text("Krank") }
                )
            } else {
                Text(
                    text = DateTimeUtils.formatMinutes(entry.workMinutes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium)
        }
    }
}