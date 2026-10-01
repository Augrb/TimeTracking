package com.augrb.timetracking.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.augrb.timetracking.ui.viewmodel.AppThemeMode
import com.augrb.timetracking.ui.viewmodel.TimeTrackerViewModel
import com.augrb.timetracking.util.CsvManager
import java.time.LocalDate

@Composable
fun SettingsDialog(
    viewModel: TimeTrackerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csvData = CsvManager.generateCsvData(uiState.recentEntries)
            val success = CsvManager.exportCsvToUri(context, uri, csvData)
            exportStatusMessage = if (success) {
                "CSV-Datei erfolgreich exportiert!"
            } else {
                "Fehler beim Speichern der CSV-Datei."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Settings, contentDescription = null)
                Text("Einstellungen")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Sektion 1: Erscheinungsbild (Theme)
                Text(
                    text = "Erscheinungsbild",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            AppThemeMode.SYSTEM -> "System-Standard"
                            AppThemeMode.LIGHT -> "Helles Design"
                            AppThemeMode.DARK -> "Dunkles Design"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (viewModel.themeMode == mode),
                                    onClick = { viewModel.selectThemeMode(mode) }
                                )
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (viewModel.themeMode == mode),
                                onClick = { viewModel.selectThemeMode(mode) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                HorizontalDivider()

                // Sektion 2: Daten-Export (CSV)
                Text(
                    text = "Daten-Export",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Exportiere alle gespeicherten Arbeitszeiteinträge als Excel-kompatible CSV-Datei (.csv).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        val defaultFilename = "zeiterfassung_export_${LocalDate.now()}.csv"
                        exportLauncher.launch(defaultFilename)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Als CSV exportieren")
                }

                exportStatusMessage?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Schließen")
            }
        }
    )
}