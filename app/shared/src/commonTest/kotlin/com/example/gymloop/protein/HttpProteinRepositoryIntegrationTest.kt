package com.example.gymloop.protein

import com.example.gymloop.protein.data.HttpProteinRepository
import com.example.gymloop.protein.domain.ProteinGoalStatus
import com.example.gymloop.protein.domain.ProteinGrams
import com.example.gymloop.protein.domain.TrackingDate
import com.example.gymloop.protein.presentation.ProteinTrackerStateHolder
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HttpProteinRepositoryIntegrationTest {

    @Test
    fun stateHolderSyncsGoalEntriesAndDeletesOverHttpApi() = runTest {
        var storedGoal: Double? = null
        val storedEntries = mutableListOf<Triple<String, Double, String>>() // id, grams, label
        val recordedRequests = mutableListOf<Pair<HttpMethod, String>>()
        var idCounter = 0

        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            recordedRequests.add(request.method to path)

            when {
                request.method == HttpMethod.Get && path == "/api/v1/protein/goal" -> {
                    if (storedGoal == null) {
                        respond(
                            content = """{"code":"GOAL_NOT_SET","message":"Kein Ziel"}""",
                            status = HttpStatusCode.NotFound,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    } else {
                        respond(
                            content = """{"dailyTargetGrams":$storedGoal,"updatedAtEpochMillis":1764500000000}""",
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    }
                }

                request.method == HttpMethod.Put && path == "/api/v1/protein/goal" -> {
                    val bodyText = (request.body as TextContent).text
                    val grams = Regex("\"dailyTargetGrams\"\\s*:\\s*([0-9.]+)")
                        .find(bodyText)!!.groupValues[1].toDouble()
                    storedGoal = grams
                    respond(
                        content = """{"dailyTargetGrams":$grams,"updatedAtEpochMillis":1764500001000}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

                request.method == HttpMethod.Get && path == "/api/v1/protein/daily" -> {
                    val date = request.url.parameters["date"] ?: "2026-11-30"
                    val entriesJson = storedEntries.joinToString(",") { (id, grams, label) ->
                        """{"id":"$id","date":"$date","amountGrams":$grams,"label":"$label","recordedAtEpochMillis":1764500002000}"""
                    }
                    val goalJson = storedGoal?.let {
                        """{"dailyTargetGrams":$it,"updatedAtEpochMillis":1764500001000}"""
                    } ?: "null"
                    respond(
                        content = """{"date":"$date","goal":$goalJson,"entries":[$entriesJson]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

                request.method == HttpMethod.Post && path == "/api/v1/protein/entries" -> {
                    val bodyText = (request.body as TextContent).text
                    val grams = Regex("\"amountGrams\"\\s*:\\s*([0-9.]+)")
                        .find(bodyText)!!.groupValues[1].toDouble()
                    val label = Regex("\"label\"\\s*:\\s*\"([^\"]+)\"")
                        .find(bodyText)!!.groupValues[1]
                    val date = Regex("\"date\"\\s*:\\s*\"([^\"]+)\"")
                        .find(bodyText)!!.groupValues[1]
                    val newId = "srv-entry-${++idCounter}"
                    storedEntries.add(Triple(newId, grams, label))
                    val entriesJson = storedEntries.joinToString(",") { (id, g, l) ->
                        """{"id":"$id","date":"$date","amountGrams":$g,"label":"$l","recordedAtEpochMillis":1764500002000}"""
                    }
                    respond(
                        content = """{"date":"$date","goal":null,"entries":[$entriesJson]}""",
                        status = HttpStatusCode.Created,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

                request.method == HttpMethod.Delete && path.startsWith("/api/v1/protein/entries/") -> {
                    val id = path.substringAfterLast("/")
                    val removed = storedEntries.removeAll { it.first == id }
                    respond(
                        content = """{"date":"2026-11-30","goal":null,"entries":[]}""",
                        status = if (removed) HttpStatusCode.OK else HttpStatusCode.NotFound,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

                else -> error("Unexpected request: ${request.method} $path")
            }
        }

        val httpClient = HttpClient(engine) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            defaultRequest {
                url("http://localhost:8080")
            }
        }

        val repository = HttpProteinRepository(httpClient)
        val stateHolder = ProteinTrackerStateHolder(
            repository = repository,
            initialDate = TrackingDate("2026-11-30"),
        )

        // Initial load: no goal set
        stateHolder.refresh()
        assertEquals(ProteinGoalStatus.NO_GOAL_SET, stateHolder.uiState.value.dailyLog.status)

        // Save goal via PUT /api/v1/protein/goal
        stateHolder.onGoalInputChanged("150")
        stateHolder.saveGoal()
        assertEquals(ProteinGrams(150.0), stateHolder.uiState.value.dailyLog.goal?.dailyTarget)
        assertEquals(ProteinGoalStatus.BELOW_GOAL, stateHolder.uiState.value.dailyLog.status)

        // Add entries via POST /api/v1/protein/entries
        stateHolder.quickAdd(40.0, "Protein-Shake")
        stateHolder.onAmountInputChanged("115")
        stateHolder.onLabelInputChanged("Lachs mit Reis")
        stateHolder.addEntry()

        // Reload from server to verify server-generated IDs & totals
        stateHolder.refresh()
        assertEquals(2, stateHolder.uiState.value.dailyLog.entries.size)
        assertEquals(ProteinGrams(155.0), stateHolder.uiState.value.dailyLog.totalConsumed)
        assertEquals(ProteinGoalStatus.GOAL_REACHED, stateHolder.uiState.value.dailyLog.status)

        // Delete first entry via DELETE /api/v1/protein/entries/{id}
        val firstId = stateHolder.uiState.value.dailyLog.entries.first().id
        stateHolder.deleteEntry(firstId)
        assertEquals(1, stateHolder.uiState.value.dailyLog.entries.size)
        assertEquals(ProteinGrams(115.0), stateHolder.uiState.value.dailyLog.totalConsumed)
        assertEquals(ProteinGoalStatus.BELOW_GOAL, stateHolder.uiState.value.dailyLog.status)

        assertTrue(recordedRequests.any { it == (HttpMethod.Put to "/api/v1/protein/goal") })
        assertTrue(recordedRequests.any { it == (HttpMethod.Post to "/api/v1/protein/entries") })
        assertTrue(recordedRequests.any { it.first == HttpMethod.Delete && it.second.startsWith("/api/v1/protein/entries/") })
    }
}
