package com.augrb.timetracking.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Linke Spalte (Datum, Zeiten, Notiz)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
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
                } else if (entry.isVacationDay) {
                    Text(
                        text = "Urlaubstag",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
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

                // Notiz (falls vorhanden) - bricht sauber in mehrere Zeilen um
                if (!entry.note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Rechte Spalte (Gesamtarbeitszeit - bleibt immer in einer Zeile)
            if (entry.isSickDay) {
                SuggestionChip(
                    onClick = { },
                    label = { Text("Krank") }
                )
            } else if (entry.isVacationDay) {
                SuggestionChip(
                    onClick = { },
                    label = { Text("Urlaub") }
                )
            } else {
                Text(
                    text = DateTimeUtils.formatMinutes(entry.workMinutes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    subtitle: String? = null,
    diffText: String? = null,
    diffIsPositive: Boolean = true,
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
            subtitle?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
            diffText?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (diffIsPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}