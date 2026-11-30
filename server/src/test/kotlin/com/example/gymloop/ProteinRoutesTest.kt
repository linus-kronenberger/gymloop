package com.example.gymloop

import com.example.gymloop.protein.api.ApiErrorResponse
import com.example.gymloop.protein.api.CreateProteinEntryRequest
import com.example.gymloop.protein.api.DailyProteinSummaryDto
import com.example.gymloop.protein.api.ProteinGoalDto
import com.example.gymloop.protein.api.SetProteinGoalRequest
import com.example.gymloop.protein.persistence.InMemoryProteinRepository
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ProteinRoutesTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun proteinGoalAndDailyEntriesFlowWorksEndToEnd() = testApplication {
        application {
            module(proteinRepository = InMemoryProteinRepository())
        }

        // 1. Initially no goal set -> 404
        val initialGoal = client.get("/api/v1/protein/goal")
        assertEquals(HttpStatusCode.NotFound, initialGoal.status)

        // 2. Set daily protein goal -> 200
        val setGoalResponse = client.put("/api/v1/protein/goal") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(SetProteinGoalRequest(dailyTargetGrams = 150.0)))
        }
        assertEquals(HttpStatusCode.OK, setGoalResponse.status)
        val savedGoal = json.decodeFromString<ProteinGoalDto>(setGoalResponse.bodyAsText())
        assertEquals(150.0, savedGoal.dailyTargetGrams)

        // 3. Log first protein entry -> 201
        val createResponse = client.post("/api/v1/protein/entries") {
            contentType(ContentType.Application.Json)
            setBody(
                json.encodeToString(
                    CreateProteinEntryRequest(
                        date = "2026-11-30",
                        amountGrams = 40.0,
                        label = "Protein-Shake",
                    ),
                ),
            )
        }
        assertEquals(HttpStatusCode.Created, createResponse.status)
        val summaryAfterCreate =
            json.decodeFromString<DailyProteinSummaryDto>(createResponse.bodyAsText())
        assertEquals(40.0, summaryAfterCreate.totalConsumedGrams)
        assertEquals(110.0, summaryAfterCreate.remainingGrams)
        assertEquals("BELOW_GOAL", summaryAfterCreate.status)
        assertEquals(1, summaryAfterCreate.entries.size)
        val createdEntryId = summaryAfterCreate.entries.first().id

        // 4. Log second entry reaching the goal
        val createResponse2 = client.post("/api/v1/protein/entries") {
            contentType(ContentType.Application.Json)
            setBody(
                json.encodeToString(
                    CreateProteinEntryRequest(
                        date = "2026-11-30",
                        amountGrams = 120.0,
                        label = "Hähnchenbowl",
                    ),
                ),
            )
        }
        assertEquals(HttpStatusCode.Created, createResponse2.status)
        val summaryGoalReached =
            json.decodeFromString<DailyProteinSummaryDto>(createResponse2.bodyAsText())
        assertEquals(160.0, summaryGoalReached.totalConsumedGrams)
        assertEquals(0.0, summaryGoalReached.remainingGrams)
        assertEquals(10.0, summaryGoalReached.excessGrams)
        assertEquals("GOAL_REACHED", summaryGoalReached.status)

        // 5. GET daily summary
        val dailyResponse = client.get("/api/v1/protein/daily?date=2026-11-30")
        assertEquals(HttpStatusCode.OK, dailyResponse.status)
        val fetchedSummary = json.decodeFromString<DailyProteinSummaryDto>(dailyResponse.bodyAsText())
        assertEquals(2, fetchedSummary.entries.size)
        assertNotNull(fetchedSummary.goal)

        // 6. Delete first entry -> back to BELOW_GOAL
        val deleteResponse = client.delete("/api/v1/protein/entries/$createdEntryId?date=2026-11-30")
        assertEquals(HttpStatusCode.OK, deleteResponse.status)
        val summaryAfterDelete =
            json.decodeFromString<DailyProteinSummaryDto>(deleteResponse.bodyAsText())
        assertEquals(120.0, summaryAfterDelete.totalConsumedGrams)
        assertEquals(30.0, summaryAfterDelete.remainingGrams)
        assertEquals("BELOW_GOAL", summaryAfterDelete.status)
    }

    @Test
    fun invalidInputsReturnStructuredBadRequestErrors() = testApplication {
        application {
            module(proteinRepository = InMemoryProteinRepository())
        }

        val badGoal = client.put("/api/v1/protein/goal") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(SetProteinGoalRequest(dailyTargetGrams = -10.0)))
        }
        assertEquals(HttpStatusCode.BadRequest, badGoal.status)
        val goalError = json.decodeFromString<ApiErrorResponse>(badGoal.bodyAsText())
        assertEquals("INVALID_PROTEIN_AMOUNT", goalError.code)

        val badDate = client.get("/api/v1/protein/daily?date=invalid-date")
        assertEquals(HttpStatusCode.BadRequest, badDate.status)
        val dateError = json.decodeFromString<ApiErrorResponse>(badDate.bodyAsText())
        assertEquals("INVALID_TRACKING_DATE", dateError.code)

        val missingDelete = client.delete("/api/v1/protein/entries/unknown-id?date=2026-11-30")
        assertEquals(HttpStatusCode.NotFound, missingDelete.status)
    }
}
