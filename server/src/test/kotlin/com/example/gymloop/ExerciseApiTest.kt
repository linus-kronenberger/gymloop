package com.example.gymloop

import com.example.gymloop.api.AddRecordRequest
import com.example.gymloop.api.CreateExerciseRequest
import com.example.gymloop.api.ErrorResponse
import com.example.gymloop.api.ExerciseDto
import com.example.gymloop.domain.ProgressTrend
import com.example.gymloop.infrastructure.persistence.PostgresExerciseRepository
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExerciseApiTest {

    @BeforeTest
    fun setUp() {
        PostgresTestSupport.resetDatabase()
    }

    private fun newRepository(): PostgresExerciseRepository =
        PostgresExerciseRepository(PostgresTestSupport.database)

    @Test
    fun `full exercise lifecycle with BETTER, SAME and WORSE trends persisted in PostgreSQL`() = testApplication {
        application {
            module(newRepository())
        }
        val client = createClient {
            install(ContentNegotiation) { json() }
        }

        val createResp = client.post("/api/v1/exercises") {
            contentType(ContentType.Application.Json)
            setBody(CreateExerciseRequest("Bankdrücken"))
        }
        assertEquals(HttpStatusCode.Created, createResp.status)
        val created = createResp.body<ExerciseDto>()
        assertEquals("Bankdrücken", created.name)
        assertEquals(ProgressTrend.INSUFFICIENT_DATA.name, created.latestTrend)

        // First record: volume = 640.0
        val r1Resp = client.post("/api/v1/exercises/${created.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 80.0, repetitions = 8, recordedAt = "2026-01-01T10:00:00Z"))
        }
        assertEquals(HttpStatusCode.Created, r1Resp.status)
        assertEquals(ProgressTrend.INSUFFICIENT_DATA.name, r1Resp.body<ExerciseDto>().latestTrend)

        // Second record: volume = 680.0 -> BETTER
        val r2Resp = client.post("/api/v1/exercises/${created.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 85.0, repetitions = 8, recordedAt = "2026-01-08T10:00:00Z"))
        }
        assertEquals(HttpStatusCode.Created, r2Resp.status)
        val afterSecond = r2Resp.body<ExerciseDto>()
        assertEquals(ProgressTrend.BETTER.name, afterSecond.latestTrend)
        assertEquals(2, afterSecond.records.size)

        // Third record: volume = 680.0 -> SAME
        val r3Resp = client.post("/api/v1/exercises/${created.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 85.0, repetitions = 8, recordedAt = "2026-01-15T10:00:00Z"))
        }
        assertEquals(HttpStatusCode.Created, r3Resp.status)
        assertEquals(ProgressTrend.SAME.name, r3Resp.body<ExerciseDto>().latestTrend)

        // Fourth record: volume = 600.0 -> WORSE
        val r4Resp = client.post("/api/v1/exercises/${created.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 75.0, repetitions = 8, recordedAt = "2026-01-22T10:00:00Z"))
        }
        assertEquals(HttpStatusCode.Created, r4Resp.status)
        assertEquals(ProgressTrend.WORSE.name, r4Resp.body<ExerciseDto>().latestTrend)

        // Reload via GET /api/v1/exercises/{id} and GET /api/v1/exercises
        val detailResp = client.get("/api/v1/exercises/${created.id}")
        assertEquals(HttpStatusCode.OK, detailResp.status)
        val detail = detailResp.body<ExerciseDto>()
        assertEquals(4, detail.records.size)
        assertEquals(listOf(640.0, 680.0, 680.0, 600.0), detail.records.map { it.volume })
        assertEquals(ProgressTrend.WORSE.name, detail.latestTrend)

        val listResp = client.get("/api/v1/exercises")
        assertEquals(HttpStatusCode.OK, listResp.status)
        val all = listResp.body<List<ExerciseDto>>()
        assertEquals(1, all.size)
        assertEquals(created.id, all.first().id)
    }

    @Test
    fun `duplicate exercise name returns 409 Conflict`() = testApplication {
        application {
            module(newRepository())
        }
        val client = createClient {
            install(ContentNegotiation) { json() }
        }

        val first = client.post("/api/v1/exercises") {
            contentType(ContentType.Application.Json)
            setBody(CreateExerciseRequest("Kreuzheben"))
        }
        assertEquals(HttpStatusCode.Created, first.status)

        val duplicate = client.post("/api/v1/exercises") {
            contentType(ContentType.Application.Json)
            setBody(CreateExerciseRequest("Kreuzheben"))
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)
        assertTrue(duplicate.body<ErrorResponse>().error.isNotBlank())
    }

    @Test
    fun `validation errors return 400 and unknown exercises return 404`() = testApplication {
        application {
            module(newRepository())
        }
        val client = createClient {
            install(ContentNegotiation) { json() }
        }

        assertEquals(HttpStatusCode.NotFound, client.get("/api/v1/exercises/unknown-id").status)
        assertEquals(
            HttpStatusCode.NotFound,
            client.post("/api/v1/exercises/unknown-id/records") {
                contentType(ContentType.Application.Json)
                setBody(AddRecordRequest(weightKg = 50.0, repetitions = 5))
            }.status
        )

        val blankName = client.post("/api/v1/exercises") {
            contentType(ContentType.Application.Json)
            setBody(CreateExerciseRequest("   "))
        }
        assertEquals(HttpStatusCode.BadRequest, blankName.status)

        val created = client.post("/api/v1/exercises") {
            contentType(ContentType.Application.Json)
            setBody(CreateExerciseRequest("Kniebeuge"))
        }.body<ExerciseDto>()

        val badWeight = client.post("/api/v1/exercises/${created.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = -5.0, repetitions = 5))
        }
        assertEquals(HttpStatusCode.BadRequest, badWeight.status)
        assertTrue(badWeight.body<ErrorResponse>().error.isNotBlank())

        val badReps = client.post("/api/v1/exercises/${created.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 100.0, repetitions = 0))
        }
        assertEquals(HttpStatusCode.BadRequest, badReps.status)
    }

    @Test
    fun `multiple exercises keep their records and trends isolated`() = testApplication {
        application {
            module(newRepository())
        }
        val client = createClient {
            install(ContentNegotiation) { json() }
        }

        val bench = client.post("/api/v1/exercises") {
            contentType(ContentType.Application.Json)
            setBody(CreateExerciseRequest("Bankdrücken"))
        }.body<ExerciseDto>()
        val squat = client.post("/api/v1/exercises") {
            contentType(ContentType.Application.Json)
            setBody(CreateExerciseRequest("Kniebeuge"))
        }.body<ExerciseDto>()

        client.post("/api/v1/exercises/${bench.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 80.0, repetitions = 8, recordedAt = "2026-01-01T10:00:00Z"))
        }
        client.post("/api/v1/exercises/${bench.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 90.0, repetitions = 8, recordedAt = "2026-01-08T10:00:00Z"))
        }
        client.post("/api/v1/exercises/${squat.id}/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 120.0, repetitions = 5, recordedAt = "2026-01-01T10:00:00Z"))
        }

        val all = client.get("/api/v1/exercises").body<List<ExerciseDto>>()
        assertEquals(2, all.size)
        val benchReloaded = all.first { it.id == bench.id }
        val squatReloaded = all.first { it.id == squat.id }

        assertEquals(2, benchReloaded.records.size)
        assertEquals(ProgressTrend.BETTER.name, benchReloaded.latestTrend)
        assertEquals(1, squatReloaded.records.size)
        assertEquals(ProgressTrend.INSUFFICIENT_DATA.name, squatReloaded.latestTrend)
    }
}
