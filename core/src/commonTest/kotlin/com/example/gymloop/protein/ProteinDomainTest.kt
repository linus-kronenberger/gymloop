package com.example.gymloop.protein

import com.example.gymloop.protein.domain.DailyProteinLog
import com.example.gymloop.protein.domain.EpochMillis
import com.example.gymloop.protein.domain.MealLabel
import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoal
import com.example.gymloop.protein.domain.ProteinGoalStatus
import com.example.gymloop.protein.domain.ProteinGrams
import com.example.gymloop.protein.domain.TrackingDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ProteinDomainTest {

    @Test
    fun proteinGramsRejectsNegativeNaNInfiniteAndExtremeValues() {
        assertFailsWith<IllegalArgumentException> { ProteinGrams(-0.1) }
        assertFailsWith<IllegalArgumentException> { ProteinGrams(Double.NaN) }
        assertFailsWith<IllegalArgumentException> { ProteinGrams(Double.POSITIVE_INFINITY) }
        assertFailsWith<IllegalArgumentException> { ProteinGrams(10_000.1) }

        assertEquals(0.0, ProteinGrams.ZERO.value)
        assertEquals(42.5, (ProteinGrams(20.2) + ProteinGrams(22.3)).value)
    }

    @Test
    fun proteinGoalRequiresPositiveTarget() {
        assertFailsWith<IllegalArgumentException> {
            ProteinGoal(dailyTarget = ProteinGrams.ZERO, updatedAt = EpochMillis(1_000L))
        }
        val goal = ProteinGoal(dailyTarget = ProteinGrams(160.0), updatedAt = EpochMillis(1_000L))
        assertEquals(160.0, goal.dailyTarget.value)
    }

    @Test
    fun proteinEntryRequiresPositiveAmountAndValidLabel() {
        val date = TrackingDate("2026-11-30")
        assertFailsWith<IllegalArgumentException> {
            ProteinEntry(
                id = ProteinEntryId("e1"),
                date = date,
                amount = ProteinGrams.ZERO,
                label = MealLabel("Shake"),
                recordedAt = EpochMillis(1_000L),
            )
        }
        assertFailsWith<IllegalArgumentException> { ProteinEntryId("   ") }
        assertFailsWith<IllegalArgumentException> { MealLabel("   ") }
        assertFailsWith<IllegalArgumentException> { MealLabel("a".repeat(81)) }
        assertEquals("Frühstück", MealLabel("  Frühstück  ").normalized)
    }

    @Test
    fun trackingDateValidatesCalendarAndNavigatesAcrossLeapYears() {
        assertFailsWith<IllegalArgumentException> { TrackingDate("2026-02-29") }
        assertFailsWith<IllegalArgumentException> { TrackingDate("2026-13-01") }
        assertFailsWith<IllegalArgumentException> { TrackingDate("30-11-2026") }

        val leapDay = TrackingDate("2024-02-29")
        assertEquals(TrackingDate("2024-02-28"), leapDay.previousDay())
        assertEquals(TrackingDate("2024-03-01"), leapDay.nextDay())

        val yearEnd = TrackingDate("2026-12-31")
        assertEquals(TrackingDate("2027-01-01"), yearEnd.nextDay())
        assertEquals(yearEnd, TrackingDate("2027-01-01").previousDay())
    }

    @Test
    fun dailyProteinLogCalculatesProgressRemainingExcessAndStatus() {
        val date = TrackingDate("2026-11-30")
        val initial = DailyProteinLog(date = date, goal = null)
        assertEquals(ProteinGrams.ZERO, initial.totalConsumed)
        assertEquals(ProteinGoalStatus.NO_GOAL_SET, initial.status)
        assertNull(initial.remainingToGoal)
        assertNull(initial.progressPercent)

        val withGoal = initial.updateGoal(
            ProteinGoal(dailyTarget = ProteinGrams(150.0), updatedAt = EpochMillis(100L)),
        )
        assertEquals(ProteinGoalStatus.BELOW_GOAL, withGoal.status)
        assertEquals(ProteinGrams(150.0), withGoal.remainingToGoal)
        assertEquals(ProteinGrams.ZERO, withGoal.excessOverGoal)
        assertEquals(0, withGoal.progressPercent)

        val afterBreakfast = withGoal.recordEntry(
            ProteinEntry(
                id = ProteinEntryId("e1"),
                date = date,
                amount = ProteinGrams(45.0),
                label = MealLabel("Skyr & Haferflocken"),
                recordedAt = EpochMillis(200L),
            ),
        )
        assertEquals(ProteinGrams(45.0), afterBreakfast.totalConsumed)
        assertEquals(ProteinGrams(105.0), afterBreakfast.remainingToGoal)
        assertEquals(30, afterBreakfast.progressPercent)
        assertEquals(ProteinGoalStatus.BELOW_GOAL, afterBreakfast.status)

        val afterDinner = afterBreakfast.recordEntry(
            ProteinEntry(
                id = ProteinEntryId("e2"),
                date = date,
                amount = ProteinGrams(120.0),
                label = MealLabel("Hähnchen & Shake"),
                recordedAt = EpochMillis(300L),
            ),
        )
        assertEquals(ProteinGrams(165.0), afterDinner.totalConsumed)
        assertEquals(ProteinGrams.ZERO, afterDinner.remainingToGoal)
        assertEquals(ProteinGrams(15.0), afterDinner.excessOverGoal)
        assertEquals(110, afterDinner.progressPercent)
        assertEquals(1.0f, afterDinner.clampedProgress)
        assertEquals(ProteinGoalStatus.GOAL_REACHED, afterDinner.status)

        val afterRemoval = afterDinner.removeEntry(ProteinEntryId("e2"))
        assertEquals(1, afterRemoval.entries.size)
        assertEquals(ProteinGrams(45.0), afterRemoval.totalConsumed)
        assertEquals(ProteinGoalStatus.BELOW_GOAL, afterRemoval.status)
    }

    @Test
    fun dailyProteinLogProtectsAggregateInvariants() {
        val date = TrackingDate("2026-11-30")
        val otherDate = TrackingDate("2026-12-01")
        val entry = ProteinEntry(
            id = ProteinEntryId("e1"),
            date = date,
            amount = ProteinGrams(30.0),
            label = MealLabel("Shake"),
            recordedAt = EpochMillis(100L),
        )
        val log = DailyProteinLog(date = date, goal = null, entries = listOf(entry))

        assertFailsWith<IllegalArgumentException> {
            log.recordEntry(entry.copy(id = ProteinEntryId("e2"), date = otherDate))
        }
        assertFailsWith<IllegalArgumentException> {
            log.recordEntry(entry)
        }
        assertFailsWith<IllegalArgumentException> {
            log.removeEntry(ProteinEntryId("unknown"))
        }
    }
}
