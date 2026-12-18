package com.augrb.timetracking.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.augrb.timetracking.data.local.TimeEntry
import com.augrb.timetracking.data.repository.TimeEntryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import androidx.core.content.edit

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK
}

class TimeTrackerViewModel(
    private val repository: TimeEntryRepository,
    context: Context
) : ViewModel() {
    private val prefs = context.getSharedPreferences("time_tracker_prefs", Context.MODE_PRIVATE)

    var themeMode by mutableStateOf(
        runCatching {
            AppThemeMode.valueOf(prefs.getString("theme_mode", AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name)
        }.getOrDefault(AppThemeMode.SYSTEM)
    )
        private set

    fun selectThemeMode(mode: AppThemeMode) {
        themeMode = mode
        prefs.edit { putString("theme_mode", mode.name) }
    }

    // Standard-Zeiten Einstellungen
    var defaultStartTime by mutableStateOf(prefs.getString("default_start_time", "08:00") ?: "08:00")
        private set
    var defaultEndTime by mutableStateOf(prefs.getString("default_end_time", "16:00") ?: "16:00")
        private set
    var defaultPauseStart by mutableStateOf(prefs.getString("default_pause_start", "11:30") ?: "11:30")
        private set
    var defaultPauseEnd by mutableStateOf(prefs.getString("default_pause_end", "12:00") ?: "12:00")
        private set

    fun updateDefaultTimes(
        startTime: String,
        endTime: String,
        pauseStart: String,
        pauseEnd: String
    ) {
        defaultStartTime = startTime
        defaultEndTime = endTime
        defaultPauseStart = pauseStart
        defaultPauseEnd = pauseEnd

        prefs.edit {
            putString("default_start_time", startTime)
                .putString("default_end_time", endTime)
                .putString("default_pause_start", pauseStart)
                .putString("default_pause_end", pauseEnd)
        }
    }

    // Wöchentliche Soll-Arbeitszeit in Stunden (z. B. 40.00)
    var weeklyTargetHoursInput by mutableStateOf(prefs.getString("weekly_target_hours", "40.00") ?: "40.00")
        private set

    val weeklyTargetHours: Double
        get() = weeklyTargetHoursInput.replace(",", ".").toDoubleOrNull() ?: 40.0

    fun updateWeeklyTargetHours(hoursInput: String) {
        weeklyTargetHoursInput = hoursInput
        prefs.edit { putString("weekly_target_hours", hoursInput) }
    }

    // Werktage pro Woche (0-7, Standard: 5)
    var workDaysPerWeek by mutableIntStateOf(prefs.getInt("work_days_per_week", 5))
        private set

    fun updateWorkDaysPerWeek(days: Int) {
        val validDays = days.coerceIn(0, 7)
        workDaysPerWeek = validDays
        prefs.edit { putInt("work_days_per_week", validDays) }
    }

    // Vorhergehender Plus-/Minusstundenstand in Stunden (z. B. 15.50 oder -8.00)
    var initialOvertimeHoursInput by mutableStateOf(prefs.getString("initial_overtime_hours", "0.00") ?: "0.00")
        private set

    val initialOvertimeHours: Double
        get() = initialOvertimeHoursInput.replace(",", ".").toDoubleOrNull() ?: 0.0

    fun updateInitialOvertimeHours(hoursInput: String) {
        initialOvertimeHoursInput = hoursInput
        prefs.edit { putString("initial_overtime_hours", hoursInput) }
    }
    // Grenzen der aktuellen Woche (Montag bis Sonntag)
    private val startOfWeek: LocalDate
        get() = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    private val endOfWeek: LocalDate
        get() = LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

    // Grenzen des aktuellen Monats (1. bis letzter Tag des Monats)
    private val startOfMonth: LocalDate
        get() = LocalDate.now().with(TemporalAdjusters.firstDayOfMonth())
    private val endOfMonth: LocalDate
        get() = LocalDate.now().with(TemporalAdjusters.lastDayOfMonth())

    // Reaktiver UI-State, der Daten aus mehreren Flows kombiniert
    val uiState: StateFlow<TimeTrackerUIState> = combine(
        repository.allEntries,
        repository.getTotalMinutesBetween(startOfWeek, endOfWeek),
        repository.getTotalMinutesBetween(startOfMonth, endOfMonth)
    ) { entries, totalMinutesOfWeek, totalMinutesOfMonth ->
        TimeTrackerUIState(
            entries,
            totalMinutesOfWeek ?: 0,
            totalMinutesOfMonth ?: 0,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimeTrackerUIState(isLoading = true)
    )

    // Arbeitszeit speichern
    fun saveTimeEntry(
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        pauseStart: LocalTime,
        pauseEnd: LocalTime,
        note: String? = null,
        isSickDay: Boolean = false,
        isVacationDay: Boolean = false
    ) {
        viewModelScope.launch {
            val isSpecialDay = isSickDay || isVacationDay
            val calculatedPauseMinutes = if (isSpecialDay) 0 else calculateNetDuration(pauseStart, pauseEnd, 0)
            val calculatedWorkMinutes = if (isSpecialDay) 0 else calculateNetDuration(startTime, endTime, calculatedPauseMinutes)

            val newEntry = TimeEntry(
                date = date,
                startTime = if (isSpecialDay) LocalTime.of(0, 0) else startTime,
                endTime = if (isSpecialDay) LocalTime.of(0, 0) else endTime,
                pauseStart = if (isSpecialDay) LocalTime.of(0, 0) else pauseStart,
                pauseEnd = if (isSpecialDay) LocalTime.of(0, 0) else pauseEnd,
                pauseMinutes = calculatedPauseMinutes,
                workMinutes = calculatedWorkMinutes,
                note = note,
                isSickDay = isSickDay,
                isVacationDay = isVacationDay
            )
            repository.insertEntry(newEntry)
        }
    }

    // Arbeitszeiteintrag aktualisieren
    fun updateTimeEntry(
        id: Long,
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        pauseStart: LocalTime,
        pauseEnd: LocalTime,
        note: String? = null,
        isSickDay: Boolean = false,
        isVacationDay: Boolean = false
    ) {
        viewModelScope.launch {
            val isSpecialDay = isSickDay || isVacationDay
            val calculatedPauseMinutes = if (isSpecialDay) 0 else calculateNetDuration(pauseStart, pauseEnd, 0)
            val calculatedWorkMinutes = if (isSpecialDay) 0 else calculateNetDuration(startTime, endTime, calculatedPauseMinutes)

            val updatedEntry = TimeEntry(
                id = id,
                date = date,
                startTime = if (isSpecialDay) LocalTime.of(0, 0) else startTime,
                endTime = if (isSpecialDay) LocalTime.of(0, 0) else endTime,
                pauseStart = if (isSpecialDay) LocalTime.of(0, 0) else pauseStart,
                pauseEnd = if (isSpecialDay) LocalTime.of(0, 0) else pauseEnd,
                pauseMinutes = calculatedPauseMinutes,
                workMinutes = calculatedWorkMinutes,
                note = note,
                isSickDay = isSickDay,
                isVacationDay = isVacationDay
            )
            repository.updateEntry(updatedEntry)
        }
    }

    // Arbeitszeiteintrag löschen
    fun deleteTimeEntry(entry: TimeEntry) {
        viewModelScope.launch {
            repository.deleteEntry(entry)
        }
    }

    // Prüft, ob ein Eintrag für das gleiche Datum Zeitüberschneidungen aufweist
    fun checkForOverlap(
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        isSickDay: Boolean = false,
        isVacationDay: Boolean = false,
        ignoreEntryId: Long = 0
    ): TimeEntry? {
        val entries = uiState.value.recentEntries
        val isSpecialDay = isSickDay || isVacationDay
        return entries.firstOrNull { existing ->
            if (existing.id == ignoreEntryId || existing.date != date) return@firstOrNull false
            if (isSpecialDay || existing.isSickDay || existing.isVacationDay) {
                true
            } else {
                timesOverlap(startTime, endTime, existing.startTime, existing.endTime)
            }
        }
    }

    private fun timesOverlap(
        start1: LocalTime,
        end1: LocalTime,
        start2: LocalTime,
        end2: LocalTime
    ): Boolean {
        val s1 = start1.toSecondOfDay()
        var e1 = end1.toSecondOfDay()
        if (e1 <= s1) e1 += 24 * 3600

        val s2 = start2.toSecondOfDay()
        var e2 = end2.toSecondOfDay()
        if (e2 <= s2) e2 += 24 * 3600

        return s1 < e2 && e1 > s2
    }

    // Hilfsfunktion: Berechnet die Netto-Arbeitszeit in Minuten
    private fun calculateNetDuration(
        startTime: LocalTime,
        endTime: LocalTime,
        pauseMinutes: Int
    ): Int {
        val startMins = startTime.toSecondOfDay() / 60
        val endMins = endTime.toSecondOfDay() / 60

        // Berücksichtigt auch Nachtschichten über Mitternacht hinaus
        val grossMins = if (endMins >= startMins) {
            endMins - startMins
        } else {
            (24 * 60 - startMins) + endMins
        }

        return (grossMins - pauseMinutes).coerceAtLeast(0)
    }
}