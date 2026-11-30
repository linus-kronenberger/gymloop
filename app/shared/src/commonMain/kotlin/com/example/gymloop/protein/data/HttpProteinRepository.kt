package com.example.gymloop.protein.data

import com.example.gymloop.protein.domain.EpochMillis
import com.example.gymloop.protein.domain.MealLabel
import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoal
import com.example.gymloop.protein.domain.ProteinGrams
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.domain.TrackingDate
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
private data class WireProteinGoalDto(
    val dailyTargetGrams: Double,
    val updatedAtEpochMillis: Long,
)

@Serializable
private data class WireSetProteinGoalRequest(
    val dailyTargetGrams: Double,
)

@Serializable
private data class WireProteinEntryDto(
    val id: String,
    val date: String,
    val amountGrams: Double,
    val label: String,
    val recordedAtEpochMillis: Long,
)

@Serializable
private data class WireCreateProteinEntryRequest(
    val date: String,
    val amountGrams: Double,
    val label: String,
)

@Serializable
private data class WireDailyProteinSummaryDto(
    val date: String,
    val goal: WireProteinGoalDto? = null,
    val entries: List<WireProteinEntryDto> = emptyList(),
)

/**
 * Ktor HTTP implementation of [ProteinRepository] communicating with the `/api/v1/protein` API.
 */
class HttpProteinRepository(
    private val httpClient: HttpClient,
) : ProteinRepository {

    override suspend fun getGoal(): ProteinGoal? {
        val response = httpClient.get("/api/v1/protein/goal")
        if (response.status == HttpStatusCode.NotFound) return null
        val dto = response.body<WireProteinGoalDto>()
        return ProteinGoal(
            dailyTarget = ProteinGrams(dto.dailyTargetGrams),
            updatedAt = EpochMillis(dto.updatedAtEpochMillis),
        )
    }

    override suspend fun saveGoal(goal: ProteinGoal): ProteinGoal {
        val response = httpClient.put("/api/v1/protein/goal") {
            contentType(ContentType.Application.Json)
            setBody(WireSetProteinGoalRequest(dailyTargetGrams = goal.dailyTarget.value))
        }
        val dto = response.body<WireProteinGoalDto>()
        return ProteinGoal(
            dailyTarget = ProteinGrams(dto.dailyTargetGrams),
            updatedAt = EpochMillis(dto.updatedAtEpochMillis),
        )
    }

    override suspend fun getEntriesForDate(date: TrackingDate): List<ProteinEntry> {
        val response = httpClient.get("/api/v1/protein/daily?date=${date.isoDate}")
        val summary = response.body<WireDailyProteinSummaryDto>()
        return summary.entries.map { it.toDomain() }
    }

    override suspend fun addEntry(entry: ProteinEntry): ProteinEntry {
        val response = httpClient.post("/api/v1/protein/entries") {
            contentType(ContentType.Application.Json)
            setBody(
                WireCreateProteinEntryRequest(
                    date = entry.date.isoDate,
                    amountGrams = entry.amount.value,
                    label = entry.label.normalized,
                ),
            )
        }
        val summary = response.body<WireDailyProteinSummaryDto>()
        return summary.entries.lastOrNull()?.toDomain() ?: entry
    }

    override suspend fun deleteEntry(entryId: ProteinEntryId): Boolean {
        val response = httpClient.delete("/api/v1/protein/entries/${entryId.value}")
        return response.status == HttpStatusCode.OK
    }

    private fun WireProteinEntryDto.toDomain(): ProteinEntry = ProteinEntry(
        id = ProteinEntryId(id),
        date = TrackingDate(date),
        amount = ProteinGrams(amountGrams),
        label = MealLabel(label),
        recordedAt = EpochMillis(recordedAtEpochMillis),
    )
}
