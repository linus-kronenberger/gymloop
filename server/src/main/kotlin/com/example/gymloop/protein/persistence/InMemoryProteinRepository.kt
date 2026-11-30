package com.example.gymloop.protein.persistence

import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoal
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.domain.TrackingDate
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicReference

/**
 * Thread-safe in-memory implementation of [ProteinRepository] for tests and local development
 * when no PostgreSQL connection is configured.
 */
class InMemoryProteinRepository : ProteinRepository {
    private val goalRef = AtomicReference<ProteinGoal?>(null)
    private val entries = CopyOnWriteArrayList<ProteinEntry>()

    override suspend fun getGoal(): ProteinGoal? = goalRef.get()

    override suspend fun saveGoal(goal: ProteinGoal): ProteinGoal {
        goalRef.set(goal)
        return goal
    }

    override suspend fun getEntriesForDate(date: TrackingDate): List<ProteinEntry> =
        entries.filter { it.date == date }.sortedBy { it.recordedAt }

    override suspend fun addEntry(entry: ProteinEntry): ProteinEntry {
        entries.add(entry)
        return entry
    }

    override suspend fun deleteEntry(entryId: ProteinEntryId): Boolean =
        entries.removeIf { it.id == entryId }
}
