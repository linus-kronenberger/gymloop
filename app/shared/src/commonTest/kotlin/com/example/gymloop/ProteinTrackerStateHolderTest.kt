package com.example.gymloop

import com.example.gymloop.protein.data.LocalProteinRepository
import com.example.gymloop.protein.domain.ProteinGoalStatus
import com.example.gymloop.protein.domain.ProteinGrams
import com.example.gymloop.protein.domain.TrackingDate
import com.example.gymloop.protein.presentation.ProteinTrackerStateHolder
import com.example.gymloop.protein.presentation.formatGrams
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProteinTrackerStateHolderTest {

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
    fun settingGoalAddingQuickEntriesAndDeletingUpdatesUiState() = runSuspend {
        val stateHolder = ProteinTrackerStateHolder(
            repository = LocalProteinRepository(),
            initialDate = TrackingDate("2026-11-30"),
            nowMillis = { 1_764_500_000_000L },
        )

        stateHolder.refresh()
        assertEquals(ProteinGoalStatus.NO_GOAL_SET, stateHolder.uiState.value.dailyLog.status)

        // Open goal editor and save valid goal with comma decimal separator
        stateHolder.openGoalEditor()
        assertTrue(stateHolder.uiState.value.isEditingGoal)
        stateHolder.onGoalInputChanged("150,5")
        stateHolder.saveGoal()

        assertFalse(stateHolder.uiState.value.isEditingGoal)
        assertEquals(ProteinGrams(150.5), stateHolder.uiState.value.dailyLog.goal?.dailyTarget)
        assertEquals(ProteinGoalStatus.BELOW_GOAL, stateHolder.uiState.value.dailyLog.status)

        // Quick-add shake and custom meal
        stateHolder.quickAdd(30.0, "Protein-Shake")
        stateHolder.onAmountInputChanged("125")
        stateHolder.onLabelInputChanged("Hähnchen mit Reis")
        stateHolder.addEntry()

        val afterEntries = stateHolder.uiState.value
        assertEquals(2, afterEntries.dailyLog.entries.size)
        assertEquals(ProteinGrams(155.0), afterEntries.dailyLog.totalConsumed)
        assertEquals(ProteinGoalStatus.GOAL_REACHED, afterEntries.dailyLog.status)
        assertEquals("", afterEntries.amountInput)
        assertEquals("", afterEntries.labelInput)
        assertNull(afterEntries.errorMessage)

        // Delete one entry
        val firstEntryId = afterEntries.dailyLog.entries.first().id
        stateHolder.deleteEntry(firstEntryId)
        assertEquals(1, stateHolder.uiState.value.dailyLog.entries.size)
        assertEquals(ProteinGrams(125.0), stateHolder.uiState.value.dailyLog.totalConsumed)
        assertEquals(ProteinGoalStatus.BELOW_GOAL, stateHolder.uiState.value.dailyLog.status)

        // Navigate to next day -> clean day with same daily goal
        stateHolder.selectNextDay()
        assertEquals(TrackingDate("2026-12-01"), stateHolder.uiState.value.selectedDate)
        assertTrue(stateHolder.uiState.value.dailyLog.entries.isEmpty())
        assertEquals(ProteinGrams(150.5), stateHolder.uiState.value.dailyLog.goal?.dailyTarget)
    }

    @Test
    fun invalidInputsSetClearGermanErrorMessage() = runSuspend {
        val stateHolder = ProteinTrackerStateHolder(repository = LocalProteinRepository())

        stateHolder.onGoalInputChanged("abc")
        stateHolder.saveGoal()
        assertNotNull(stateHolder.uiState.value.errorMessage)

        stateHolder.onAmountInputChanged("-5")
        stateHolder.addEntry()
        assertNotNull(stateHolder.uiState.value.errorMessage)

        assertEquals("150 g", formatGrams(150.0))
        assertEquals("42,5 g", formatGrams(42.5))
    }
}
