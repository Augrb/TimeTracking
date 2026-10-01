package com.augrb.timetracking.data.repository

import com.augrb.timetracking.data.local.TimeEntry
import com.augrb.timetracking.data.local.TimeEntryDao
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class TimeEntryRepository(private val dao: TimeEntryDao) {
    val allEntries: Flow<List<TimeEntry>> = dao.getAllEntries()

    suspend fun insertEntry(entry: TimeEntry) {
        dao.insertEntry(entry)
    }

    suspend fun updateEntry(entry: TimeEntry) {
        dao.updateEntry(entry)
    }

    suspend fun deleteEntry(entry: TimeEntry) {
        dao.deleteEntry(entry)
    }

    fun getEntriesBetween(startDate: LocalDate, endDate: LocalDate): Flow<List<TimeEntry>> {
        return dao.getEntriesBetweenDates(startDate, endDate)
    }

    fun getTotalMinutesBetween(startDate: LocalDate, endDate: LocalDate): Flow<Int?> {
        return dao.getTotalMinutesBetweenDates(startDate, endDate)
    }
}