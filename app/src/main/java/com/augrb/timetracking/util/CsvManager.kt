package com.augrb.timetracking.util

import android.content.Context
import android.net.Uri
import com.augrb.timetracking.data.local.TimeEntry
import java.time.LocalTime
import java.util.Locale

object CsvManager {

    /**
     * Erzeugt eine CSV-Zeichenkette aus einer Liste von TimeEntry-Objekten.
     */
    fun generateCsvData(entries: List<TimeEntry>): String {
        val sb = StringBuilder()
        sb.append("Datum;Startzeit;Endzeit;Pausenbeginn;Pausenende;Pausenminuten;Arbeitsminuten;Arbeitszeit (HH:mm);Eintragsart;Notiz\n")

        val dateFormatter = DateTimeUtils.DATE_FORMATTER_GERMAN
        entries.sortedBy { it.date }.forEach { entry ->
            val dateStr = entry.date.format(dateFormatter)
            val noteFormatted = entry.note?.replace(";", ",")?.replace("\n", " ") ?: ""

            val typeStr = when {
                entry.isSickDay -> "Krankheitstag"
                entry.isVacationDay -> "Urlaubstag"
                else -> "Arbeitstag"
            }

            if (entry.isSickDay || entry.isVacationDay) {
                sb.append("$dateStr;-;-;-;-;0;0;00:00;$typeStr;$noteFormatted\n")
            } else {
                val pStartStr = if (entry.pauseMinutes == 0 && entry.pauseStart == LocalTime.of(0, 0)) "-" else entry.pauseStart.toString()
                val pEndStr = if (entry.pauseMinutes == 0 && entry.pauseEnd == LocalTime.of(0, 0)) "-" else entry.pauseEnd.toString()
                val hours = entry.workMinutes / 60
                val mins = entry.workMinutes % 60
                val formattedDuration = String.format(Locale.getDefault(), "%02d:%02d", hours, mins)

                sb.append("$dateStr;${entry.startTime};${entry.endTime};$pStartStr;$pEndStr;${entry.pauseMinutes};${entry.workMinutes};$formattedDuration;$typeStr;$noteFormatted\n")
            }
        }
        return sb.toString()
    }

    /**
     * Schreibt den CSV-Inhalt in eine URI (Storage Access Framework).
     */
    fun exportCsvToUri(context: Context, uri: Uri, csvContent: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                // UTF-8 BOM schreiben für korrekte Umlautdarstellung in Microsoft Excel
                outputStream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                outputStream.write(csvContent.toByteArray(Charsets.UTF_8))
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}