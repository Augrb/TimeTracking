package com.augrb.timetracking.util

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    val DATE_FORMATTER_GERMAN: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMAN)
    val DAY_DATE_FORMATTER_GERMAN: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, dd.MM.yyyy", Locale.GERMAN)
    val MONTH_YEAR_FORMATTER_GERMAN: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN)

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