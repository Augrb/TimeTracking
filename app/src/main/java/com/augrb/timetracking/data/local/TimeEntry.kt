package com.augrb.timetracking.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "time_entries",
    indices = [Index(value = ["date", "startTime"])]
)
data class TimeEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val pauseStart: LocalTime,
    val pauseEnd: LocalTime,
    val pauseMinutes: Int,
    val workMinutes: Int,
    val note: String? = null,
    val isSickDay: Boolean = false,
    val isVacationDay: Boolean = false
)