package com.example.gymloop.protein.data

import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoal
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.domain.TrackingDate

/**
 * Multiplatform in-memory [ProteinRepository] usable across Android, iOS, JS, and WasmJS.
 */
class LocalProteinRepository(
    initialGoal: ProteinGoal? = null,
    initialEntries: List<ProteinEntry> = emptyList(),
) : ProteinRepository {
    private var currentGoal: ProteinGoal? = initialGoal
    private val entries = initialEntries.toMutableList()

    override suspend fun getGoal(): ProteinGoal? = currentGoal

    override suspend fun saveGoal(goal: ProteinGoal): ProteinGoal {
        currentGoal = goal
        return goal
    }

    override suspend fun getEntriesForDate(date: TrackingDate): List<ProteinEntry> =
        entries.filter { it.date == date }.sortedBy { it.recordedAt }

    override suspend fun addEntry(entry: ProteinEntry): ProteinEntry {
        entries.add(entry)
        return entry
    }

    override suspend fun deleteEntry(entryId: ProteinEntryId): Boolean {
        val index = entries.indexOfFirst { it.id == entryId }
        if (index < 0) return false
        entries.removeAt(index)
        return true
    }
}
