package com.augrb.timetracking.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TimeEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: TimeEntry): Long

    @Update
    suspend fun updateEntry(entry: TimeEntry)

    @Delete
    suspend fun deleteEntry(entry: TimeEntry)

    @Query("SELECT * FROM time_entries WHERE id = :id")
    fun getEntryById(id: Long): Flow<TimeEntry?>

    @Query("DELETE FROM time_entries WHERE id = :id")
    fun deleteEntryById(id: Long)

    @Query("SELECT * FROM time_entries ORDER BY date DESC")
    fun getAllEntries(): Flow<List<TimeEntry>>

    @Query("SELECT * FROM time_entries WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getEntriesBetweenDates(startDate: LocalDate, endDate: LocalDate): Flow<List<TimeEntry>>

    @Query("SELECT COALESCE(SUM(workMinutes), 0) FROM time_entries WHERE date BETWEEN :startDate AND :endDate")
    fun getTotalMinutesBetweenDates(startDate: LocalDate, endDate: LocalDate): Flow<Int?>
}