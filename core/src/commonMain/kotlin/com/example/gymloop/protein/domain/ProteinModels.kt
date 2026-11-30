package com.example.gymloop.protein.domain

import kotlin.math.roundToInt

/**
 * Daily protein intake target configured by the user.
 */
data class ProteinGoal(
    val dailyTarget: ProteinGrams,
    val updatedAt: EpochMillis,
) {
    init {
        require(dailyTarget.value > 0.0) {
            "Daily protein goal must be greater than 0g."
        }
    }
}

/**
 * A single logged protein intake entry for a specific calendar date.
 */
data class ProteinEntry(
    val id: ProteinEntryId,
    val date: TrackingDate,
    val amount: ProteinGrams,
    val label: MealLabel,
    val recordedAt: EpochMillis,
) {
    init {
        require(amount.value > 0.0) {
            "Protein entry amount must be greater than 0g."
        }
    }
}

/**
 * Domain status indicating how the user's daily protein intake compares to their daily goal.
 */
enum class ProteinGoalStatus {
    NO_GOAL_SET,
    BELOW_GOAL,
    GOAL_REACHED,
}

/**
 * Aggregate root representing all protein intake entries and the active goal for a single day.
 * Encapsulates invariants and progress calculations.
 */
data class DailyProteinLog(
    val date: TrackingDate,
    val goal: ProteinGoal?,
    val entries: List<ProteinEntry> = emptyList(),
) {
    init {
        require(entries.all { it.date == date }) {
            "All protein entries in a DailyProteinLog must match the log date ($date)."
        }
        val uniqueIds = entries.map { it.id }.toSet()
        require(uniqueIds.size == entries.size) {
            "DailyProteinLog must not contain duplicate entry IDs."
        }
    }

    val totalConsumed: ProteinGrams
        get() = entries.fold(ProteinGrams.ZERO) { acc, entry -> acc + entry.amount }

    val remainingToGoal: ProteinGrams?
        get() = goal?.let { totalConsumed.remainingTowards(it.dailyTarget) }

    val excessOverGoal: ProteinGrams?
        get() = goal?.let { totalConsumed.excessOver(it.dailyTarget) }

    val progressRatio: Double?
        get() = goal?.let { totalConsumed.value / it.dailyTarget.value }

    val clampedProgress: Float
        get() = (progressRatio ?: 0.0).coerceIn(0.0, 1.0).toFloat()

    val progressPercent: Int?
        get() = progressRatio?.let { (it * 100.0).roundToInt() }

    val status: ProteinGoalStatus
        get() {
            val activeGoal = goal ?: return ProteinGoalStatus.NO_GOAL_SET
            return if (totalConsumed >= activeGoal.dailyTarget) {
                ProteinGoalStatus.GOAL_REACHED
            } else {
                ProteinGoalStatus.BELOW_GOAL
            }
        }

    fun recordEntry(entry: ProteinEntry): DailyProteinLog {
        require(entry.date == date) {
            "Cannot record entry for ${entry.date} in log for $date."
        }
        require(entries.none { it.id == entry.id }) {
            "Protein entry with id ${entry.id.value} already exists."
        }
        val updatedEntries = (entries + entry).sortedBy { it.recordedAt }
        return copy(entries = updatedEntries)
    }

    fun removeEntry(entryId: ProteinEntryId): DailyProteinLog {
        require(entries.any { it.id == entryId }) {
            "Protein entry with id ${entryId.value} not found."
        }
        return copy(entries = entries.filterNot { it.id == entryId })
    }

    fun updateGoal(newGoal: ProteinGoal): DailyProteinLog = copy(goal = newGoal)
}
