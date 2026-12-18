package com.augrb.timetracking.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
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

object DateTimeUtils {
    val DATE_FORMATTER_GERMAN: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMAN)
    val DAY_DATE_FORMATTER_GERMAN: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, dd.MM.yyyy", Locale.GERMAN)
    val MONTH_YEAR_FORMATTER_GERMAN: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN)

    /**
     * Ermittelt den Kalenderwochen-Schlüssel für ein Datum.
     */
    fun getCalendarWeekKey(date: LocalDate): CalendarWeekKey {
        val weekFields = WeekFields.of(Locale.GERMAN)
        val weekNumber = date.get(weekFields.weekOfWeekBasedYear())
        val weekYear = date.get(weekFields.weekBasedYear())
        val startDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val endDate = date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        return CalendarWeekKey(weekYear, weekNumber, startDate, endDate)
    }

    /**
     * Hilfsfunktion zum flexiblen Parsen von Uhrzeiten (z. B. "08:00", "8:00" oder "0800").
     */
    fun parseTime(input: String): LocalTime? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed == "-") return null
        return try {
            val parts = trimmed.split(":")
            if (parts.size == 2) {
                val hour = parts[0].trim().toInt()
                val minute = parts[1].trim().toInt()
                if (hour in 0..23 && minute in 0..59) {
                    LocalTime.of(hour, minute)
                } else null
            } else if (parts.size == 1 && trimmed.length in 3..4) {
                val hour = trimmed.dropLast(2).toInt()
                val minute = trimmed.takeLast(2).toInt()
                if (hour in 0..23 && minute in 0..59) {
                    LocalTime.of(hour, minute)
                } else null
            } else {
                LocalTime.parse(trimmed)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Formatiert eine LocalTime in "HH:mm".
     */
    fun formatLocalTime(time: LocalTime): String {
        return String.format(Locale.getDefault(), "%02d:%02d", time.hour, time.minute)
    }

    /**
     * Formatiert Minuten in Stunden und Minuten (z. B. 480 = "8 Std. 00 Min.").
     */
    fun formatMinutes(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d Std. %02d Min.", hours, minutes)
        } else {
            String.format(Locale.getDefault(), "%d Min.", minutes)
        }
    }

    /**
     * Formatiert Differenzminuten in Plus- / Minusstunden (z. B. +150 = "+ 2 Std. 30 Min.", -480 = "- 8 Std. 00 Min.").
     */
    fun formatDifferenceMinutes(diffMinutes: Int): String {
        val absMinutes = kotlin.math.abs(diffMinutes)
        val hours = absMinutes / 60
        val mins = absMinutes % 60
        val formatted = if (hours > 0) {
            String.format(Locale.getDefault(), "%d Std. %02d Min.", hours, mins)
        } else {
            String.format(Locale.getDefault(), "%d Min.", mins)
        }

        return when {
            diffMinutes > 0 -> "+ $formatted"
            diffMinutes < 0 -> "- $formatted"
            else -> "0 Std. 00 Min."
        }
    }
}