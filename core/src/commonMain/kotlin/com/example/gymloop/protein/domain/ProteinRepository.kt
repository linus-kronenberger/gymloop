package com.example.gymloop.protein.domain

/**
 * Persistence boundary for daily protein goals and intake entries.
 */
interface ProteinRepository {
    suspend fun getGoal(): ProteinGoal?
    suspend fun saveGoal(goal: ProteinGoal): ProteinGoal
    suspend fun getEntriesForDate(date: TrackingDate): List<ProteinEntry>
    suspend fun addEntry(entry: ProteinEntry): ProteinEntry
    suspend fun deleteEntry(entryId: ProteinEntryId): Boolean
}
