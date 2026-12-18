package com.augrb.timetracking.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.augrb.timetracking.ui.viewmodel.AppThemeMode
import com.augrb.timetracking.ui.viewmodel.TimeTrackerViewModel
import com.augrb.timetracking.util.CsvManager
import com.augrb.timetracking.util.DateTimeUtils
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    viewModel: TimeTrackerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }

    // Standard-Zeiten, Soll-Arbeitszeit, Werktage & Startguthaben lokale States
    var defaultStartInput by remember { mutableStateOf(viewModel.defaultStartTime) }
    var defaultEndInput by remember { mutableStateOf(viewModel.defaultEndTime) }
    var defaultPauseStartInput by remember { mutableStateOf(viewModel.defaultPauseStart) }
    var defaultPauseEndInput by remember { mutableStateOf(viewModel.defaultPauseEnd) }
    var weeklyTargetInput by remember { mutableStateOf(viewModel.weeklyTargetHoursInput) }
    var workDaysInput by remember { mutableStateOf(viewModel.workDaysPerWeek.toString()) }
    var initialOvertimeInput by remember { mutableStateOf(viewModel.initialOvertimeHoursInput) }
    var activeDefaultPickerField by remember { mutableStateOf<TimeField?>(null) }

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

                // Sektion 2: Standard-Zeiten Vorauswahl
                Text(
                    text = "Standard-Zeiten Vorauswahl",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Legen Sie fest, welche Zeiten beim Erfassen eines neuen Tages automatisch vorausgewählt werden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = defaultStartInput,
                        onValueChange = {
                            defaultStartInput = it
                            if (DateTimeUtils.parseTime(it) != null) {
                                viewModel.updateDefaultTimes(it, defaultEndInput, defaultPauseStartInput, defaultPauseEndInput)
                            }
                        },
                        label = { Text("Arbeitsstart") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            TextButton(onClick = { activeDefaultPickerField = TimeField.START_TIME }) {
                                Text("🕒")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = defaultEndInput,
                        onValueChange = {
                            defaultEndInput = it
                            if (DateTimeUtils.parseTime(it) != null) {
                                viewModel.updateDefaultTimes(defaultStartInput, it, defaultPauseStartInput, defaultPauseEndInput)
                            }
                        },
                        label = { Text("Arbeitsende") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            TextButton(onClick = { activeDefaultPickerField = TimeField.END_TIME }) {
                                Text("🕒")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = defaultPauseStartInput,
                        onValueChange = {
                            defaultPauseStartInput = it
                            if (DateTimeUtils.parseTime(it) != null) {
                                viewModel.updateDefaultTimes(defaultStartInput, defaultEndInput, it, defaultPauseEndInput)
                            }
                        },
                        label = { Text("Pausenbeginn") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            TextButton(onClick = { activeDefaultPickerField = TimeField.PAUSE_START }) {
                                Text("🕒")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = defaultPauseEndInput,
                        onValueChange = {
                            defaultPauseEndInput = it
                            if (DateTimeUtils.parseTime(it) != null) {
                                viewModel.updateDefaultTimes(defaultStartInput, defaultEndInput, defaultPauseStartInput, it)
                            }
                        },
                        label = { Text("Pausenende") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            TextButton(onClick = { activeDefaultPickerField = TimeField.PAUSE_END }) {
                                Text("🕒")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider()

                // Sektion 3: Soll-Arbeitszeit, Werktage & Überstundenkonto
                Text(
                    text = "Soll-Arbeitszeit, Werktage & Startguthaben",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Legen Sie Soll-Stunden, Werktage (0-7) und einen bestehenden Überstunden-Startwert (z. B. 15.50 oder -8.00) fest.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = weeklyTargetInput,
                        onValueChange = { newInput ->
                            if (newInput.matches(Regex("""^\d*([.,]\d{0,2})?$"""))) {
                                weeklyTargetInput = newInput
                                viewModel.updateWeeklyTargetHours(newInput)
                            }
                        },
                        label = { Text("Soll-Std./Woche") },
                        placeholder = { Text("z.B. 40.00") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = workDaysInput,
                        onValueChange = { newInput ->
                            if (newInput.isEmpty()) {
                                workDaysInput = ""
                                viewModel.updateWorkDaysPerWeek(0)
                            } else {
                                val parsed = newInput.toIntOrNull()
                                if (parsed != null && parsed in 0..7) {
                                    workDaysInput = newInput
                                    viewModel.updateWorkDaysPerWeek(parsed)
                                }
                            }
                        },
                        label = { Text("Werktage (0-7)") },
                        placeholder = { Text("z.B. 5") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = initialOvertimeInput,
                    onValueChange = { newInput ->
                        if (newInput.matches(Regex("""^[+-]?\d*([.,]\d{0,2})?$"""))) {
                            initialOvertimeInput = newInput
                            viewModel.updateInitialOvertimeHours(newInput)
                        }
                    },
                    label = { Text("Startguthaben Überstunden (Std.)") },
                    placeholder = { Text("z.B. 15.50 oder -8.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                // Sektion 4: Daten-Export (CSV)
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

    // TimePicker Dialog für Standard-Zeiten
    activeDefaultPickerField?.let { field ->
        val currentTime = when (field) {
            TimeField.START_TIME -> DateTimeUtils.parseTime(defaultStartInput) ?: LocalTime.of(8, 0)
            TimeField.END_TIME -> DateTimeUtils.parseTime(defaultEndInput) ?: LocalTime.of(16, 0)
            TimeField.PAUSE_START -> DateTimeUtils.parseTime(defaultPauseStartInput) ?: LocalTime.of(11, 30)
            TimeField.PAUSE_END -> DateTimeUtils.parseTime(defaultPauseEndInput) ?: LocalTime.of(12, 0)
        }

        val timePickerState = rememberTimePickerState(
            initialHour = currentTime.hour,
            initialMinute = currentTime.minute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { activeDefaultPickerField = null },
            confirmButton = {
                TextButton(onClick = {
                    val newTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    val formattedTime = DateTimeUtils.formatLocalTime(newTime)
                    when (field) {
                        TimeField.START_TIME -> defaultStartInput = formattedTime
                        TimeField.END_TIME -> defaultEndInput = formattedTime
                        TimeField.PAUSE_START -> defaultPauseStartInput = formattedTime
                        TimeField.PAUSE_END -> defaultPauseEndInput = formattedTime
                    }
                    viewModel.updateDefaultTimes(
                        defaultStartInput,
                        defaultEndInput,
                        defaultPauseStartInput,
                        defaultPauseEndInput
                    )
                    activeDefaultPickerField = null
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDefaultPickerField = null }) {
                    Text("Abbrechen")
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}