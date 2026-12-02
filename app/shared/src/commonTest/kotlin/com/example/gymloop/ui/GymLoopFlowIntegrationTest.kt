package com.example.gymloop.ui

import com.example.gymloop.data.HttpExerciseRepository
import com.example.gymloop.domain.ProgressTrend
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class GymLoopFlowIntegrationTest {

    @Serializable
    private data class RecordPayload(
        val id: String,
        val weightKg: Double,
        val repetitions: Int,
        val volume: Double,
        val recordedAt: String
    )

    @Serializable
    private data class ExercisePayload(
        val id: String,
        val name: String,
        val latestTrend: String,
        val records: List<RecordPayload>
    )

    @Serializable
    private data class CreateRequest(val name: String)

    @Serializable
    private data class AddRecordRequest(val weightKg: Double, val repetitions: Int, val recordedAt: String)

    private val testDispatcher = StandardTestDispatcher()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createStatefulHttpRepository(): HttpExerciseRepository {
        val store = mutableListOf<ExercisePayload>()
        var nextId = 1

        val engine = MockEngine.create {
            dispatcher = testDispatcher
            addHandler { request ->
                val path = request.url.encodedPath
                when {
                    request.method == HttpMethod.Get && path == "/api/v1/exercises" -> {
                        respond(json.encodeToString(store), HttpStatusCode.OK, jsonHeaders)
                    }
                    request.method == HttpMethod.Post && path == "/api/v1/exercises" -> {
                        val req = json.decodeFromString<CreateRequest>((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
                        if (store.any { it.name.equals(req.name, ignoreCase = true) }) {
                            respond("""{"error":"Übung '${req.name}' existiert bereits."}""", HttpStatusCode.Conflict, jsonHeaders)
                        } else {
                            val created = ExercisePayload(
                                id = "ex-${nextId++}",
                                name = req.name,
                                latestTrend = ProgressTrend.INSUFFICIENT_DATA.name,
                                records = emptyList()
                            )
                            store += created
                            respond(json.encodeToString(created), HttpStatusCode.Created, jsonHeaders)
                        }
                    }
                    request.method == HttpMethod.Post && path.startsWith("/api/v1/exercises/") && path.endsWith("/records") -> {
                        val exerciseId = path.removePrefix("/api/v1/exercises/").removeSuffix("/records")
                        val idx = store.indexOfFirst { it.id == exerciseId }
                        if (idx < 0) {
                            respond("""{"error":"Übung nicht gefunden"}""", HttpStatusCode.NotFound, jsonHeaders)
                        } else {
                            val req = json.decodeFromString<AddRecordRequest>((request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString())
                            val record = RecordPayload(
                                id = "rec-${nextId++}",
                                weightKg = req.weightKg,
                                repetitions = req.repetitions,
                                volume = req.weightKg * req.repetitions,
                                recordedAt = req.recordedAt
                            )
                            val updatedRecords = store[idx].records + record
                            val trend = if (updatedRecords.size < 2) {
                                ProgressTrend.INSUFFICIENT_DATA
                            } else {
                                val prev = updatedRecords[updatedRecords.lastIndex - 1].volume
                                val curr = updatedRecords.last().volume
                                when {
                                    curr > prev -> ProgressTrend.BETTER
                                    curr < prev -> ProgressTrend.WORSE
                                    else -> ProgressTrend.SAME
                                }
                            }
                            val updated = store[idx].copy(records = updatedRecords, latestTrend = trend.name)
                            store[idx] = updated
                            respond(json.encodeToString(updated), HttpStatusCode.Created, jsonHeaders)
                        }
                    }
                    else -> respond("""{"error":"Not found"}""", HttpStatusCode.NotFound, jsonHeaders)
                }
            }
        }

        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(json) }
        }
        return HttpExerciseRepository(client, baseUrl = "http://localhost:8080")
    }

    @Test
    fun `end-to-end ViewModel + HttpExerciseRepository flow handles CRUD, trends and duplicate errors`() =
        runTest(testDispatcher) {
            val viewModel = GymLoopViewModel(createStatefulHttpRepository())
            advanceUntilIdle()

            val initial = assertIs<GymLoopUiState.Content>(viewModel.uiState.value)
            assertEquals(0, initial.exercises.size)

            // Create two exercises
            viewModel.createExercise("Bankdrücken")
            advanceUntilIdle()
            viewModel.createExercise("Kniebeuge")
            advanceUntilIdle()

            val afterCreates = assertIs<GymLoopUiState.Content>(viewModel.uiState.value)
            assertEquals(listOf("Bankdrücken", "Kniebeuge"), afterCreates.exercises.map { it.name.value })
            val squatId = afterCreates.selectedExerciseId!!

            // Duplicate exercise surfaces server conflict error without losing content
            viewModel.createExercise("Bankdrücken")
            advanceUntilIdle()
            val afterConflict = assertIs<GymLoopUiState.Content>(viewModel.uiState.value)
            assertNotNull(afterConflict.actionError)

            viewModel.clearActionError()
            assertNull(assertIs<GymLoopUiState.Content>(viewModel.uiState.value).actionError)

            // Add records and verify BETTER -> WORSE trend transitions
            viewModel.addRecord(squatId, 100.0, 5)
            advanceUntilIdle()
            viewModel.addRecord(squatId, 110.0, 5)
            advanceUntilIdle()
            assertEquals(
                ProgressTrend.BETTER,
                assertIs<GymLoopUiState.Content>(viewModel.uiState.value).selectedExercise?.latestTrend()
            )

            viewModel.addRecord(squatId, 95.0, 5)
            advanceUntilIdle()
            assertEquals(
                ProgressTrend.WORSE,
                assertIs<GymLoopUiState.Content>(viewModel.uiState.value).selectedExercise?.latestTrend()
            )

            // Refresh reloads full state from HTTP backend and preserves selection
            viewModel.refresh()
            advanceUntilIdle()
            val refreshed = assertIs<GymLoopUiState.Content>(viewModel.uiState.value)
            assertEquals(2, refreshed.exercises.size)
            assertEquals(squatId, refreshed.selectedExerciseId)
            assertEquals(3, refreshed.selectedExercise?.records?.size)
        }
}
