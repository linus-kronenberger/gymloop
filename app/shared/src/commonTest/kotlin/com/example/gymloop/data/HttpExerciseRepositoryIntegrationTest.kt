package com.example.gymloop.data

import com.example.gymloop.domain.ExerciseId
import com.example.gymloop.domain.ExerciseName
import com.example.gymloop.domain.ProgressTrend
import com.example.gymloop.domain.Repetitions
import com.example.gymloop.domain.WeightKg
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
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HttpExerciseRepositoryIntegrationTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun buildClient(engine: MockEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = true
                }
            )
        }
    }

    @Test
    fun `listExercises deserializes exercises, records and calculates trend`() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/exercises", request.url.encodedPath)
            respond(
                content = """
                    [
                      {
                        "id": "ex-1",
                        "name": "Bankdrücken",
                        "latestTrend": "BETTER",
                        "records": [
                          {
                            "id": "r-1",
                            "weightKg": 80.0,
                            "repetitions": 8,
                            "volume": 640.0,
                            "recordedAt": "2026-01-01T10:00:00Z"
                          },
                          {
                            "id": "r-2",
                            "weightKg": 85.0,
                            "repetitions": 8,
                            "volume": 680.0,
                            "recordedAt": "2026-01-08T10:00:00Z"
                          }
                        ]
                      }
                    ]
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders
            )
        }

        val repo = HttpExerciseRepository(buildClient(engine), baseUrl = "http://localhost:8080")
        val exercises = repo.listExercises()

        assertEquals(1, exercises.size)
        val bench = exercises.first()
        assertEquals(ExerciseId("ex-1"), bench.id)
        assertEquals("Bankdrücken", bench.name.value)
        assertEquals(2, bench.records.size)
        assertEquals(ProgressTrend.BETTER, bench.latestTrend())
    }

    @Test
    fun `getExercise returns null on 404 and domain model on 200`() = runTest {
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/exercises/unknown" -> respond(
                    content = """{"error":"Übung nicht gefunden"}""",
                    status = HttpStatusCode.NotFound,
                    headers = jsonHeaders
                )
                "/api/v1/exercises/ex-1" -> respond(
                    content = """{"id":"ex-1","name":"Kniebeuge","latestTrend":"INSUFFICIENT_DATA","records":[]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                else -> error("Unexpected path: ${request.url.encodedPath}")
            }
        }

        val repo = HttpExerciseRepository(buildClient(engine), baseUrl = "http://localhost:8080")
        assertNull(repo.getExercise(ExerciseId("unknown")))

        val found = repo.getExercise(ExerciseId("ex-1"))
        assertNotNull(found)
        assertEquals("Kniebeuge", found.name.value)
    }

    @Test
    fun `createExercise and addRecord send JSON payloads and map server errors`() = runTest {
        val engine = MockEngine { request ->
            when {
                request.method == HttpMethod.Post && request.url.encodedPath == "/api/v1/exercises" -> {
                    val bodyText = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                    if (bodyText.contains("Duplikat")) {
                        respond(
                            content = """{"error":"Übung existiert bereits"}""",
                            status = HttpStatusCode.Conflict,
                            headers = jsonHeaders
                        )
                    } else {
                        respond(
                            content = """{"id":"ex-2","name":"Kreuzheben","latestTrend":"INSUFFICIENT_DATA","records":[]}""",
                            status = HttpStatusCode.Created,
                            headers = jsonHeaders
                        )
                    }
                }
                request.method == HttpMethod.Post && request.url.encodedPath == "/api/v1/exercises/ex-2/records" -> {
                    val bodyText = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                    assertTrue(bodyText.contains("140.0"))
                    assertTrue(bodyText.contains("\"repetitions\":5"))
                    respond(
                        content = """
                            {
                              "id": "ex-2",
                              "name": "Kreuzheben",
                              "latestTrend": "INSUFFICIENT_DATA",
                              "records": [
                                {
                                  "id": "rec-1",
                                  "weightKg": 140.0,
                                  "repetitions": 5,
                                  "volume": 700.0,
                                  "recordedAt": "2026-02-01T12:00:00Z"
                                }
                              ]
                            }
                        """.trimIndent(),
                        status = HttpStatusCode.Created,
                        headers = jsonHeaders
                    )
                }
                else -> error("Unexpected request: ${request.method} ${request.url.encodedPath}")
            }
        }

        val repo = HttpExerciseRepository(buildClient(engine), baseUrl = "http://localhost:8080")

        val created = repo.createExercise(ExerciseName.of("Kreuzheben"))
        assertEquals(ExerciseId("ex-2"), created.id)

        val updated = repo.addRecord(
            exerciseId = created.id,
            weightKg = WeightKg(140.0),
            repetitions = Repetitions(5),
            recordedAt = Instant.parse("2026-02-01T12:00:00Z")
        )
        assertEquals(1, updated.records.size)
        assertEquals(700.0, updated.records.first().volume.value)

        val conflict = assertFailsWith<IllegalStateException> {
            repo.createExercise(ExerciseName.of("Duplikat"))
        }
        assertEquals("Übung existiert bereits", conflict.message)
    }
}
