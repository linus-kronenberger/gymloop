package com.example.gymloop.protein.api

import com.example.gymloop.protein.domain.DailyProteinLog
import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinGoal
import kotlinx.serialization.Serializable

@Serializable
data class ProteinGoalDto(
    val dailyTargetGrams: Double,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class SetProteinGoalRequest(
    val dailyTargetGrams: Double,
)

@Serializable
data class ProteinEntryDto(
    val id: String,
    val date: String,
    val amountGrams: Double,
    val label: String,
    val recordedAtEpochMillis: Long,
)

@Serializable
data class CreateProteinEntryRequest(
    val date: String,
    val amountGrams: Double,
    val label: String,
)

@Serializable
data class DailyProteinSummaryDto(
    val date: String,
    val goal: ProteinGoalDto?,
    val entries: List<ProteinEntryDto>,
    val totalConsumedGrams: Double,
    val remainingGrams: Double?,
    val excessGrams: Double?,
    val progressPercent: Int?,
    val status: String,
)

@Serializable
data class ApiErrorResponse(
    val code: String,
    val message: String,
)

fun ProteinGoal.toDto(): ProteinGoalDto = ProteinGoalDto(
    dailyTargetGrams = dailyTarget.value,
    updatedAtEpochMillis = updatedAt.value,
)

fun ProteinEntry.toDto(): ProteinEntryDto = ProteinEntryDto(
    id = id.value,
    date = date.isoDate,
    amountGrams = amount.value,
    label = label.normalized,
    recordedAtEpochMillis = recordedAt.value,
)

fun DailyProteinLog.toDto(): DailyProteinSummaryDto = DailyProteinSummaryDto(
    date = date.isoDate,
    goal = goal?.toDto(),
    entries = entries.map { it.toDto() },
    totalConsumedGrams = totalConsumed.value,
    remainingGrams = remainingToGoal?.value,
    excessGrams = excessOverGoal?.value,
    progressPercent = progressPercent,
    status = status.name,
)
