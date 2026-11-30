package com.example.gymloop.protein.application

import com.example.gymloop.protein.domain.DailyProteinLog
import com.example.gymloop.protein.domain.DomainResult
import com.example.gymloop.protein.domain.EpochMillis
import com.example.gymloop.protein.domain.MealLabel
import com.example.gymloop.protein.domain.ProteinDomainError
import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoal
import com.example.gymloop.protein.domain.ProteinGrams
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.domain.TrackingDate

class GetDailyProteinLogUseCase(
    private val repository: ProteinRepository,
) {
    suspend operator fun invoke(date: TrackingDate): DailyProteinLog {
        val goal = repository.getGoal()
        val entries = repository.getEntriesForDate(date).sortedBy { it.recordedAt }
        return DailyProteinLog(date = date, goal = goal, entries = entries)
    }

    suspend fun byIsoDate(rawDate: String): DomainResult<DailyProteinLog> {
        if (!TrackingDate.isValidIsoDate(rawDate)) {
            return DomainResult.Failure(ProteinDomainError.InvalidTrackingDate(rawDate))
        }
        return DomainResult.Success(invoke(TrackingDate(rawDate)))
    }
}

class SetProteinGoalUseCase(
    private val repository: ProteinRepository,
) {
    suspend operator fun invoke(
        dailyTargetGrams: Double,
        now: EpochMillis,
    ): DomainResult<ProteinGoal> {
        if (!dailyTargetGrams.isFinite() || dailyTargetGrams <= 0.0 || dailyTargetGrams > ProteinGrams.MAX_GRAMS) {
            return DomainResult.Failure(ProteinDomainError.InvalidProteinAmount(dailyTargetGrams))
        }
        val goal = ProteinGoal(
            dailyTarget = ProteinGrams(dailyTargetGrams),
            updatedAt = now,
        )
        val saved = repository.saveGoal(goal)
        return DomainResult.Success(saved)
    }
}

class LogProteinEntryUseCase(
    private val repository: ProteinRepository,
) {
    suspend operator fun invoke(
        entryId: ProteinEntryId,
        rawDate: String,
        amountGrams: Double,
        rawLabel: String,
        recordedAt: EpochMillis,
    ): DomainResult<DailyProteinLog> {
        if (!TrackingDate.isValidIsoDate(rawDate)) {
            return DomainResult.Failure(ProteinDomainError.InvalidTrackingDate(rawDate))
        }
        if (!amountGrams.isFinite() || amountGrams <= 0.0 || amountGrams > ProteinGrams.MAX_GRAMS) {
            return DomainResult.Failure(ProteinDomainError.InvalidProteinAmount(amountGrams))
        }
        val trimmedLabel = rawLabel.trim()
        if (trimmedLabel.isEmpty()) {
            return DomainResult.Failure(
                ProteinDomainError.InvalidMealLabel("Bezeichnung der Mahlzeit darf nicht leer sein."),
            )
        }
        if (trimmedLabel.length > MealLabel.MAX_LENGTH) {
            return DomainResult.Failure(
                ProteinDomainError.InvalidMealLabel(
                    "Bezeichnung darf maximal ${MealLabel.MAX_LENGTH} Zeichen lang sein.",
                ),
            )
        }

        val date = TrackingDate(rawDate)
        val existingEntries = repository.getEntriesForDate(date)
        if (existingEntries.any { it.id == entryId }) {
            return DomainResult.Failure(ProteinDomainError.DuplicateEntryId(entryId))
        }

        val entry = ProteinEntry(
            id = entryId,
            date = date,
            amount = ProteinGrams(amountGrams),
            label = MealLabel(trimmedLabel),
            recordedAt = recordedAt,
        )

        val goal = repository.getGoal()
        val currentLog = DailyProteinLog(date = date, goal = goal, entries = existingEntries)
        val updatedLog = currentLog.recordEntry(entry)

        repository.addEntry(entry)
        return DomainResult.Success(updatedLog)
    }
}

class DeleteProteinEntryUseCase(
    private val repository: ProteinRepository,
) {
    suspend operator fun invoke(
        date: TrackingDate,
        entryId: ProteinEntryId,
    ): DomainResult<DailyProteinLog> {
        val deleted = repository.deleteEntry(entryId)
        if (!deleted) {
            return DomainResult.Failure(ProteinDomainError.EntryNotFound(entryId))
        }
        val goal = repository.getGoal()
        val remainingEntries = repository.getEntriesForDate(date).sortedBy { it.recordedAt }
        return DomainResult.Success(
            DailyProteinLog(date = date, goal = goal, entries = remainingEntries),
        )
    }
}
