package com.augrb.timetracking.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.augrb.timetracking.data.local.TimeEntry
import com.augrb.timetracking.util.DateTimeUtils
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEntryDialog(
    entry: TimeEntry,
    onDismiss: () -> Unit,
    onCheckForOverlap: (LocalDate, LocalTime, LocalTime, Boolean, Boolean) -> TimeEntry?,
    onSave: (
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        pauseStart: LocalTime,
        pauseEnd: LocalTime,
        note: String?,
        isSickDay: Boolean,
        isVacationDay: Boolean
    ) -> Unit,
    onDelete: () -> Unit
) {
    var selectedDate by remember { mutableStateOf(entry.date) }
    var isSickDay by remember { mutableStateOf(entry.isSickDay) }
    var isVacationDay by remember { mutableStateOf(entry.isVacationDay) }
    var noPause by remember { mutableStateOf(entry.pauseMinutes == 0 && !entry.isSickDay && !entry.isVacationDay) }
    var startTimeInput by remember { mutableStateOf(DateTimeUtils.formatLocalTime(entry.startTime)) }
    var endTimeInput by remember { mutableStateOf(DateTimeUtils.formatLocalTime(entry.endTime)) }
    var pauseStartInput by remember { mutableStateOf(DateTimeUtils.formatLocalTime(entry.pauseStart)) }
    var pauseEndInput by remember { mutableStateOf(DateTimeUtils.formatLocalTime(entry.pauseEnd)) }
    var noteInput by remember { mutableStateOf(entry.note ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var overlappingEntryForWarning by remember { mutableStateOf<TimeEntry?>(null) }

    // Dialog-Steuerung für Picker
    var showDatePicker by remember { mutableStateOf(false) }
    var activeTimePickerField by remember { mutableStateOf<TimeField?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Eintrag bearbeiten") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Datumsanzeige mit Ändern-Button
                OutlinedCard(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Datum",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedDate.format(DateTimeUtils.DATE_FORMATTER_GERMAN),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        TextButton(onClick = { showDatePicker = true }) {
                            Text("Ändern")
                        }
                    }
                }

                // Eintragsart Auswahl (Arbeit, Krankheit, Urlaub)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Eintragsart",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = !isSickDay && !isVacationDay,
                            onClick = {
                                isSickDay = false
                                isVacationDay = false
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                            icon = {}
                        ) {
                            Text("Arbeit")
                        }
                        SegmentedButton(
                            selected = isSickDay,
                            onClick = {
                                isSickDay = true
                                isVacationDay = false
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                            icon = {}
                        ) {
                            Text("Krankheit")
                        }
                        SegmentedButton(
                            selected = isVacationDay,
                            onClick = {
                                isSickDay = false
                                isVacationDay = true
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                            icon = {}
                        ) {
                            Text("Urlaub")
                        }
                    }
                }

                if (!isSickDay && !isVacationDay) {
                    // Startzeit und Endzeit
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startTimeInput,
                            onValueChange = {
                                startTimeInput = it
                                errorMessage = null
                            },
                            label = { Text("Startzeit") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = startTimeInput.isNotEmpty() && DateTimeUtils.parseTime(startTimeInput) == null,
                            trailingIcon = {
                                TextButton(onClick = { activeTimePickerField = TimeField.START_TIME }) {
                                    Text("🕒")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = endTimeInput,
                            onValueChange = {
                                endTimeInput = it
                                errorMessage = null
                            },
                            label = { Text("Endzeit") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = endTimeInput.isNotEmpty() && DateTimeUtils.parseTime(endTimeInput) == null,
                            trailingIcon = {
                                TextButton(onClick = { activeTimePickerField = TimeField.END_TIME }) {
                                    Text("🕒")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Keine Pause Checkbox
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Keine Pause gemacht",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Checkbox(
                            checked = noPause,
                            onCheckedChange = { isChecked ->
                                noPause = isChecked
                                if (isChecked) {
                                    pauseStartInput = "00:00"
                                    pauseEndInput = "00:00"
                                }
                            }
                        )
                    }

                    if (!noPause) {
                        // Pausenstart und Pausenende
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = pauseStartInput,
                                onValueChange = { newInput ->
                                    pauseStartInput = newInput
                                    errorMessage = null
                                    val parsedPauseStart = DateTimeUtils.parseTime(newInput)
                                    if (parsedPauseStart != null) {
                                        val autoPauseEnd = parsedPauseStart.plusMinutes(30)
                                        pauseEndInput = DateTimeUtils.formatLocalTime(autoPauseEnd)
                                    }
                                },
                                label = { Text("Pausenbeginn") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = pauseStartInput.isNotEmpty() && DateTimeUtils.parseTime(pauseStartInput) == null,
                                trailingIcon = {
                                    TextButton(onClick = { activeTimePickerField = TimeField.PAUSE_START }) {
                                        Text("🕒")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = pauseEndInput,
                                onValueChange = {
                                    pauseEndInput = it
                                    errorMessage = null
                                },
                                label = { Text("Pausenende") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = pauseEndInput.isNotEmpty() && DateTimeUtils.parseTime(pauseEndInput) == null,
                                trailingIcon = {
                                    TextButton(onClick = { activeTimePickerField = TimeField.PAUSE_END }) {
                                        Text("🕒")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Notizen
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Notizen") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Fehlermeldung
                errorMessage?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val isSpecialDay = isSickDay || isVacationDay
                    if (isSpecialDay) {
                        errorMessage = null
                        val overlap = onCheckForOverlap(selectedDate, LocalTime.of(0, 0), LocalTime.of(0, 0), isSickDay, isVacationDay)
                        if (overlap != null) {
                            overlappingEntryForWarning = overlap
                        } else {
                            onSave(
                                selectedDate,
                                LocalTime.of(0, 0),
                                LocalTime.of(0, 0),
                                LocalTime.of(0, 0),
                                LocalTime.of(0, 0),
                                noteInput.ifBlank { null },
                                isSickDay,
                                isVacationDay
                            )
                        }
                    } else {
                        val parsedStart = DateTimeUtils.parseTime(startTimeInput)
                        val parsedEnd = DateTimeUtils.parseTime(endTimeInput)
                        val parsedPauseStart = if (noPause) LocalTime.of(0, 0) else DateTimeUtils.parseTime(pauseStartInput)
                        val parsedPauseEnd = if (noPause) LocalTime.of(0, 0) else DateTimeUtils.parseTime(pauseEndInput)

                        when {
                            parsedStart == null -> errorMessage = "Ungültige Startzeit"
                            parsedEnd == null -> errorMessage = "Ungültige Endzeit"
                            !noPause && parsedPauseStart == null -> errorMessage = "Ungültiger Pausenbeginn"
                            !noPause && parsedPauseEnd == null -> errorMessage = "Ungültiges Pausenende"
                            else -> {
                                errorMessage = null
                                val overlap = onCheckForOverlap(selectedDate, parsedStart, parsedEnd, false, false)
                                if (overlap != null) {
                                    overlappingEntryForWarning = overlap
                                } else {
                                    onSave(
                                        selectedDate,
                                        parsedStart,
                                        parsedEnd,
                                        parsedPauseStart ?: LocalTime.of(0, 0),
                                        parsedPauseEnd ?: LocalTime.of(0, 0),
                                        noteInput.ifBlank { null },
                                        false,
                                        false
                                    )
                                }
                            }
                        }
                    }
                }
            ) {
                Text("Speichern")
            }
        },
        dismissButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showDeleteConfirmDialog = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Löschen")
                }

                TextButton(onClick = onDismiss) {
                    Text("Abbrechen")
                }
            }
        }
    )

    // Überschneidungs-Warnungsdialog (Speichern bei Überschneidung verboten)
    overlappingEntryForWarning?.let { overlap ->
        AlertDialog(
            onDismissRequest = { overlappingEntryForWarning = null },
            title = { Text("Zeitüberschneidung nicht möglich") },
            text = {
                val details = when {
                    overlap.isSickDay -> "Krankheitstag"
                    overlap.isVacationDay -> "Urlaubstag"
                    else -> "${overlap.startTime} - ${overlap.endTime}"
                }
                Text(
                    "Am ${selectedDate.format(DateTimeUtils.DATE_FORMATTER_GERMAN)} existiert bereits ein Eintrag " +
                            "($details), der sich mit diesem Zeitraum überschneidet.\n\n" +
                            "Es darf nur jeweils ein einziger Eintrag für diesen Zeitraum existieren. " +
                            "Bitte passe die Zeiten an."
                )
            },
            confirmButton = {
                Button(onClick = { overlappingEntryForWarning = null }) {
                    Text("Verstanden")
                }
            }
        )
    }

    // Löschen Bestätigungs-Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Eintrag löschen?") },
            text = { Text("Möchtest du diesen Arbeitszeiteintrag wirklich löschen?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    // DatePicker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Abbrechen")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // TimePicker Dialog
    activeTimePickerField?.let { field ->
        val currentTime = when (field) {
            TimeField.START_TIME -> DateTimeUtils.parseTime(startTimeInput) ?: entry.startTime
            TimeField.END_TIME -> DateTimeUtils.parseTime(endTimeInput) ?: entry.endTime
            TimeField.PAUSE_START -> DateTimeUtils.parseTime(pauseStartInput) ?: entry.pauseStart
            TimeField.PAUSE_END -> DateTimeUtils.parseTime(pauseEndInput) ?: entry.pauseEnd
        }

        val timePickerState = rememberTimePickerState(
            initialHour = currentTime.hour,
            initialMinute = currentTime.minute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { activeTimePickerField = null },
            confirmButton = {
                TextButton(onClick = {
                    val newTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    val formattedTime = DateTimeUtils.formatLocalTime(newTime)
                    when (field) {
                        TimeField.START_TIME -> startTimeInput = formattedTime
                        TimeField.END_TIME -> endTimeInput = formattedTime
                        TimeField.PAUSE_START -> {
                            pauseStartInput = formattedTime
                            val autoPauseEnd = newTime.plusMinutes(30)
                            pauseEndInput = DateTimeUtils.formatLocalTime(autoPauseEnd)
                        }
                        TimeField.PAUSE_END -> pauseEndInput = formattedTime
                    }
                    errorMessage = null
                    activeTimePickerField = null
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTimePickerField = null }) {
                    Text("Abbrechen")
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}