package com.augrb.timetracking.ui.screens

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
import com.augrb.timetracking.ui.components.TimeField
import com.augrb.timetracking.ui.viewmodel.TimeTrackerViewModel
import com.augrb.timetracking.util.DateTimeUtils
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    viewModel: TimeTrackerViewModel,
    onEntrySaved: () -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var isSickDay by remember { mutableStateOf(false) }
    var isVacationDay by remember { mutableStateOf(false) }
    var noPause by remember { mutableStateOf(false) }
    var startTimeInput by remember(viewModel.defaultStartTime) { mutableStateOf(viewModel.defaultStartTime) }
    var endTimeInput by remember(viewModel.defaultEndTime) { mutableStateOf(viewModel.defaultEndTime) }
    var pauseStartInput by remember(viewModel.defaultPauseStart) { mutableStateOf(viewModel.defaultPauseStart) }
    var pauseEndInput by remember(viewModel.defaultPauseEnd) { mutableStateOf(viewModel.defaultPauseEnd) }
    var noteInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var overlappingEntryForWarning by remember { mutableStateOf<TimeEntry?>(null) }

    // Dialog-Steuerung für Picker
    var showDatePicker by remember { mutableStateOf(false) }
    var activeTimePickerField by remember { mutableStateOf<TimeField?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Arbeitszeit erfassen",
            style = MaterialTheme.typography.headlineMedium
        )

        // Datumsanzeige mit DatePicker-Button
        OutlinedCard(
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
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
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                TextButton(onClick = { showDatePicker = true }) {
                    Text("Datum ändern")
                }
            }
        }

        // Eintragsart Auswahl (Arbeit, Krankheit, Urlaub)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
            // Eingabefelder für Arbeitsstart und -ende
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = startTimeInput,
                    onValueChange = {
                        startTimeInput = it
                        errorMessage = null
                    },
                    label = { Text("Startzeit (hh:mm)") },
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
                    label = { Text("Endzeit (hh:mm)") },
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
                        } else {
                            pauseStartInput = viewModel.defaultPauseStart
                            pauseEndInput = viewModel.defaultPauseEnd
                        }
                    }
                )
            }

            if (!noPause) {
                // Eingabefelder für Pausenstart und -ende
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                        label = { Text("Pausenbeginn (hh:mm)") },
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
                        label = { Text("Pausenende (hh:mm)") },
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

        // Fehlermeldung anzeigen, falls Eingabe ungültig
        errorMessage?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Eingabefeld für Notizen
        OutlinedTextField(
            value = noteInput,
            onValueChange = { noteInput = it },
            label = { Text("Notizen") },
            modifier = Modifier.fillMaxWidth()
        )

        // Speichern Button
        Button(
            onClick = {
                val isSpecialDay = isSickDay || isVacationDay
                if (isSpecialDay) {
                    errorMessage = null
                    val overlap = viewModel.checkForOverlap(
                        selectedDate,
                        LocalTime.of(0, 0),
                        LocalTime.of(0, 0),
                        isSickDay = isSickDay,
                        isVacationDay = isVacationDay
                    )
                    if (overlap != null) {
                        overlappingEntryForWarning = overlap
                    } else {
                        viewModel.saveTimeEntry(
                            date = selectedDate,
                            startTime = LocalTime.of(0, 0),
                            endTime = LocalTime.of(0, 0),
                            pauseStart = LocalTime.of(0, 0),
                            pauseEnd = LocalTime.of(0, 0),
                            note = noteInput.ifBlank { null },
                            isSickDay = isSickDay,
                            isVacationDay = isVacationDay
                        )
                        // Reset inputs back to defaults
                        startTimeInput = viewModel.defaultStartTime
                        endTimeInput = viewModel.defaultEndTime
                        pauseStartInput = viewModel.defaultPauseStart
                        pauseEndInput = viewModel.defaultPauseEnd
                        noteInput = ""
                        isSickDay = false
                        isVacationDay = false
                        noPause = false
                        onEntrySaved()
                    }
                } else {
                    val parsedStart = DateTimeUtils.parseTime(startTimeInput)
                    val parsedEnd = DateTimeUtils.parseTime(endTimeInput)
                    val parsedPauseStart = if (noPause) LocalTime.of(0, 0) else DateTimeUtils.parseTime(pauseStartInput)
                    val parsedPauseEnd = if (noPause) LocalTime.of(0, 0) else DateTimeUtils.parseTime(pauseEndInput)

                    when {
                        parsedStart == null -> errorMessage = "Ungültige Startzeit (z.B. 08:00)"
                        parsedEnd == null -> errorMessage = "Ungültige Endzeit (z.B. 16:00)"
                        !noPause && parsedPauseStart == null -> errorMessage = "Ungültiger Pausenbeginn (z.B. 11:30)"
                        !noPause && parsedPauseEnd == null -> errorMessage = "Ungültiges Pausenende (z.B. 12:00)"
                        else -> {
                            errorMessage = null
                            val overlap = viewModel.checkForOverlap(
                                selectedDate,
                                parsedStart,
                                parsedEnd,
                                isSickDay = false,
                                isVacationDay = false
                            )
                            if (overlap != null) {
                                overlappingEntryForWarning = overlap
                            } else {
                                viewModel.saveTimeEntry(
                                    date = selectedDate,
                                    startTime = parsedStart,
                                    endTime = parsedEnd,
                                    pauseStart = parsedPauseStart ?: LocalTime.of(0, 0),
                                    pauseEnd = parsedPauseEnd ?: LocalTime.of(0, 0),
                                    note = noteInput.ifBlank { null },
                                    isSickDay = false,
                                    isVacationDay = false
                                )
                                // Reset inputs back to defaults
                                startTimeInput = viewModel.defaultStartTime
                                endTimeInput = viewModel.defaultEndTime
                                pauseStartInput = viewModel.defaultPauseStart
                                pauseEndInput = viewModel.defaultPauseEnd
                                noteInput = ""
                                noPause = false
                                onEntrySaved()
                            }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Eintrag speichern")
        }
    }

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
            TimeField.START_TIME -> DateTimeUtils.parseTime(startTimeInput) ?: LocalTime.of(8, 0)
            TimeField.END_TIME -> DateTimeUtils.parseTime(endTimeInput) ?: LocalTime.of(16, 0)
            TimeField.PAUSE_START -> DateTimeUtils.parseTime(pauseStartInput) ?: LocalTime.of(11, 30)
            TimeField.PAUSE_END -> DateTimeUtils.parseTime(pauseEndInput) ?: LocalTime.of(12, 0)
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