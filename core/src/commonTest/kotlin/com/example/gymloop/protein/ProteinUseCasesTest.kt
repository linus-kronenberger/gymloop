package com.example.gymloop.protein

import com.example.gymloop.protein.application.DeleteProteinEntryUseCase
import com.example.gymloop.protein.application.GetDailyProteinLogUseCase
import com.example.gymloop.protein.application.LogProteinEntryUseCase
import com.example.gymloop.protein.application.SetProteinGoalUseCase
import com.example.gymloop.protein.domain.DomainResult
import com.example.gymloop.protein.domain.EpochMillis
import com.example.gymloop.protein.domain.ProteinDomainError
import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoal
import com.example.gymloop.protein.domain.ProteinGoalStatus
import com.example.gymloop.protein.domain.ProteinGrams
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.domain.TrackingDate
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ProteinUseCasesTest {

    private class FakeProteinRepository : ProteinRepository {
        private var goal: ProteinGoal? = null
        private val entries = mutableListOf<ProteinEntry>()

        override suspend fun getGoal(): ProteinGoal? = goal

        override suspend fun saveGoal(goal: ProteinGoal): ProteinGoal {
            this.goal = goal
            return goal
        }

        override suspend fun getEntriesForDate(date: TrackingDate): List<ProteinEntry> =
            entries.filter { it.date == date }

        override suspend fun addEntry(entry: ProteinEntry): ProteinEntry {
            entries.add(entry)
            return entry
        }

        override suspend fun deleteEntry(entryId: ProteinEntryId): Boolean =
            entries.removeAll { it.id == entryId }
    }

    private fun runSuspend(block: suspend () -> Unit) {
        var outcome: Result<Unit>? = null
        block.startCoroutine(
            object : Continuation<Unit> {
                override val context = EmptyCoroutineContext
                override fun resumeWith(result: Result<Unit>) {
                    outcome = result
                }
            },
        )
        outcome!!.getOrThrow()
    }

    @Test
    fun setGoalLogEntriesAndDeleteWorkEndToEnd() = runSuspend {
        val repo = FakeProteinRepository()
        val getDailyLog = GetDailyProteinLogUseCase(repo)
        val setGoal = SetProteinGoalUseCase(repo)
        val logEntry = LogProteinEntryUseCase(repo)
        val deleteEntry = DeleteProteinEntryUseCase(repo)

        val goalResult = setGoal(dailyTargetGrams = 140.0, now = EpochMillis(1_000L))
        assertIs<DomainResult.Success<ProteinGoal>>(goalResult)
        assertEquals(ProteinGrams(140.0), goalResult.value.dailyTarget)

        val logResult1 = logEntry(
            entryId = ProteinEntryId("entry-1"),
            rawDate = "2026-11-30",
            amountGrams = 35.0,
            rawLabel = "Whey Shake",
            recordedAt = EpochMillis(2_000L),
        )
        assertIs<DomainResult.Success<*>>(logResult1)

        val logResult2 = logEntry(
            entryId = ProteinEntryId("entry-2"),
            rawDate = "2026-11-30",
            amountGrams = 110.0,
            rawLabel = "Mittag- & Abendessen",
            recordedAt = EpochMillis(3_000L),
        )
        val updatedLog = assertIs<DomainResult.Success<*>>(logResult2).value
        assertEquals(
            ProteinGrams(145.0),
            getDailyLog(TrackingDate("2026-11-30")).totalConsumed,
        )
        assertEquals(
            ProteinGoalStatus.GOAL_REACHED,
            getDailyLog(TrackingDate("2026-11-30")).status,
        )
        assertEquals(updatedLog, getDailyLog(TrackingDate("2026-11-30")))

        val deleteResult = deleteEntry(TrackingDate("2026-11-30"), ProteinEntryId("entry-2"))
        val afterDelete = assertIs<DomainResult.Success<*>>(deleteResult)
        assertEquals(
            ProteinGrams(35.0),
            getDailyLog(TrackingDate("2026-11-30")).totalConsumed,
        )
        assertEquals(afterDelete.value, getDailyLog(TrackingDate("2026-11-30")))
    }

    @Test
    fun useCasesReturnExplicitDomainErrorsOnInvalidInput() = runSuspend {
        val repo = FakeProteinRepository()
        val setGoal = SetProteinGoalUseCase(repo)
        val logEntry = LogProteinEntryUseCase(repo)
        val deleteEntry = DeleteProteinEntryUseCase(repo)
        val getDailyLog = GetDailyProteinLogUseCase(repo)

        val invalidGoal = setGoal(dailyTargetGrams = 0.0, now = EpochMillis(1_000L))
        assertIs<ProteinDomainError.InvalidProteinAmount>(
            assertIs<DomainResult.Failure>(invalidGoal).error,
        )

        val invalidDate = getDailyLog.byIsoDate("2026-99-99")
        assertIs<ProteinDomainError.InvalidTrackingDate>(
            assertIs<DomainResult.Failure>(invalidDate).error,
        )

        val invalidLabel = logEntry(
            entryId = ProteinEntryId("entry-1"),
            rawDate = "2026-11-30",
            amountGrams = 25.0,
            rawLabel = "   ",
            recordedAt = EpochMillis(2_000L),
        )
        assertIs<ProteinDomainError.InvalidMealLabel>(
            assertIs<DomainResult.Failure>(invalidLabel).error,
        )

        val missingDelete = deleteEntry(TrackingDate("2026-11-30"), ProteinEntryId("does-not-exist"))
        assertIs<ProteinDomainError.EntryNotFound>(
            assertIs<DomainResult.Failure>(missingDelete).error,
        )
    }
}
