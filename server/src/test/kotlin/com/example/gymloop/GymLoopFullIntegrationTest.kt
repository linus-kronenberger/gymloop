package com.example.gymloop

import com.example.gymloop.api.AddRecordRequest
import com.example.gymloop.api.CreateExerciseRequest
import com.example.gymloop.api.ExerciseDto
import com.example.gymloop.api.auth.AuthResponse
import com.example.gymloop.api.auth.LoginRequest
import com.example.gymloop.api.auth.RegisterRequest
import com.example.gymloop.api.auth.UserProfileResponse
import com.example.gymloop.domain.ProgressTrend
import com.example.gymloop.infrastructure.auth.InMemoryUserRepository
import com.example.gymloop.infrastructure.auth.JwtConfig
import com.example.gymloop.infrastructure.persistence.DatabaseFactory
import com.example.gymloop.infrastructure.persistence.PostgresExerciseRepository
import com.example.gymloop.protein.api.CreateProteinEntryRequest
import com.example.gymloop.protein.api.DailyProteinSummaryDto
import com.example.gymloop.protein.api.ProteinGoalDto
import com.example.gymloop.protein.api.SetProteinGoalRequest
import com.example.gymloop.protein.domain.EpochMillis
import com.example.gymloop.protein.domain.MealLabel
import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoal
import com.example.gymloop.protein.domain.ProteinGrams
import com.example.gymloop.protein.domain.TrackingDate
import com.example.gymloop.protein.persistence.PostgresProteinRepository
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GymLoopFullIntegrationTest {

    private val testJwtConfig = JwtConfig(
        secret = "integration-test-secret-key-at-least-32-bytes",
        issuer = "gymloop-integration",
        audience = "gymloop-clients",
        realm = "gymloop",
        expirationMillis = 3_600_000L,
    )

    private fun newH2JdbcUrl(prefix: String): String =
        "jdbc:h2:mem:${prefix}_${System.nanoTime()};MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"

    @Test
    fun fullUserJourneyAuthExercisesAndProteinTracking() = testApplication {
        val jdbcUrl = newH2JdbcUrl("gymloop_e2e")
        val exerciseDb = DatabaseFactory.init(
            jdbcUrl = jdbcUrl,
            user = "sa",
            password = "",
            driverClassName = "org.h2.Driver",
        )
        val exerciseRepository = PostgresExerciseRepository(exerciseDb)
        val proteinRepository = PostgresProteinRepository(
            jdbcUrl = jdbcUrl,
            user = "sa",
            password = "",
        )

        application {
            module(
                repository = exerciseRepository,
                jwtConfig = testJwtConfig,
                userRepository = InMemoryUserRepository(),
                proteinRepository = proteinRepository,
            )
        }

        val client = createClient {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }

        // 1. Register user and verify JWT session via /api/v1/auth/me
        val registerResponse = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest(email = "max@gymloop.app", password = "StrongPassword123!"))
        }
        assertEquals(HttpStatusCode.Created, registerResponse.status)
        val auth = registerResponse.body<AuthResponse>()
        assertTrue(auth.token.isNotBlank())

        val meResponse = client.get("/api/v1/auth/me") {
            header(HttpHeaders.Authorization, "Bearer ${auth.token}")
        }
        assertEquals(HttpStatusCode.OK, meResponse.status)
        assertEquals("max@gymloop.app", meResponse.body<UserProfileResponse>().email)

        // 2. Create exercise and record two personal records -> verify BETTER trend
        val exerciseResponse = client.post("/api/v1/exercises") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer ${auth.token}")
            setBody(CreateExerciseRequest(name = "Bankdrücken"))
        }
        assertEquals(HttpStatusCode.Created, exerciseResponse.status)
        val exerciseId = exerciseResponse.body<ExerciseDto>().id

        client.post("/api/v1/exercises/$exerciseId/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 80.0, repetitions = 8, recordedAt = "2026-11-20T10:00:00Z"))
        }
        val secondRecordResp = client.post("/api/v1/exercises/$exerciseId/records") {
            contentType(ContentType.Application.Json)
            setBody(AddRecordRequest(weightKg = 85.0, repetitions = 8, recordedAt = "2026-11-30T10:00:00Z"))
        }
        assertEquals(HttpStatusCode.Created, secondRecordResp.status)
        assertEquals(ProgressTrend.BETTER.name, secondRecordResp.body<ExerciseDto>().latestTrend)

        // 3. Set daily protein goal (160 g) and log meals across the day
        val goalResponse = client.put("/api/v1/protein/goal") {
            contentType(ContentType.Application.Json)
            setBody(SetProteinGoalRequest(dailyTargetGrams = 160.0))
        }
        assertEquals(HttpStatusCode.OK, goalResponse.status)
        assertEquals(160.0, goalResponse.body<ProteinGoalDto>().dailyTargetGrams)

        client.post("/api/v1/protein/entries") {
            contentType(ContentType.Application.Json)
            setBody(CreateProteinEntryRequest(date = "2026-11-30", amountGrams = 45.0, label = "Skyr & Hafer"))
        }
        val shakeResp = client.post("/api/v1/protein/entries") {
            contentType(ContentType.Application.Json)
            setBody(CreateProteinEntryRequest(date = "2026-11-30", amountGrams = 35.0, label = "Whey Shake"))
        }
        val shakeId = shakeResp.body<DailyProteinSummaryDto>().entries.last().id

        val dinnerResp = client.post("/api/v1/protein/entries") {
            contentType(ContentType.Application.Json)
            setBody(CreateProteinEntryRequest(date = "2026-11-30", amountGrams = 85.0, label = "Hähnchen & Reis"))
        }
        val fullDay = dinnerResp.body<DailyProteinSummaryDto>()
        assertEquals(165.0, fullDay.totalConsumedGrams)
        assertEquals(0.0, fullDay.remainingGrams)
        assertEquals(5.0, fullDay.excessGrams)
        assertEquals("GOAL_REACHED", fullDay.status)

        // 4. Delete shake -> back to BELOW_GOAL with 30g remaining
        val afterDelete = client.delete("/api/v1/protein/entries/$shakeId?date=2026-11-30")
            .body<DailyProteinSummaryDto>()
        assertEquals(130.0, afterDelete.totalConsumedGrams)
        assertEquals(30.0, afterDelete.remainingGrams)
        assertEquals("BELOW_GOAL", afterDelete.status)

        // 5. Next day has 0g consumed but retains the 160g daily goal
        val nextDay = client.get("/api/v1/protein/daily?date=2026-12-01")
            .body<DailyProteinSummaryDto>()
        assertEquals(0.0, nextDay.totalConsumedGrams)
        assertEquals(160.0, nextDay.remainingGrams)
        val nextDayGoal = assertNotNull(nextDay.goal)
        assertEquals(160.0, nextDayGoal.dailyTargetGrams)
    }

    @Test
    fun postgresProteinRepositoryPersistsGoalUpsertsChronologicalEntriesAndDeletes() = runBlocking {
        val repo = PostgresProteinRepository(
            jdbcUrl = newH2JdbcUrl("protein_sql"),
            user = "sa",
            password = "",
        )

        // Goal upsert (insert then update via ON CONFLICT)
        repo.saveGoal(ProteinGoal(ProteinGrams(140.0), EpochMillis(1_000L)))
        assertEquals(ProteinGrams(140.0), repo.getGoal()?.dailyTarget)

        repo.saveGoal(ProteinGoal(ProteinGrams(175.0), EpochMillis(2_000L)))
        val updatedGoal = repo.getGoal()
        assertNotNull(updatedGoal)
        assertEquals(ProteinGrams(175.0), updatedGoal.dailyTarget)
        assertEquals(EpochMillis(2_000L), updatedGoal.updatedAt)

        // Entries inserted out of order are returned chronologically per date
        val day1 = TrackingDate("2026-11-30")
        val day2 = TrackingDate("2026-12-01")
        repo.addEntry(
            ProteinEntry(
                id = ProteinEntryId("late"),
                date = day1,
                amount = ProteinGrams(50.0),
                label = MealLabel("Abendessen"),
                recordedAt = EpochMillis(20_000L),
            ),
        )
        repo.addEntry(
            ProteinEntry(
                id = ProteinEntryId("early"),
                date = day1,
                amount = ProteinGrams(30.0),
                label = MealLabel("Frühstück"),
                recordedAt = EpochMillis(10_000L),
            ),
        )
        repo.addEntry(
            ProteinEntry(
                id = ProteinEntryId("other-day"),
                date = day2,
                amount = ProteinGrams(40.0),
                label = MealLabel("Shake"),
                recordedAt = EpochMillis(30_000L),
            ),
        )

        val day1Entries = repo.getEntriesForDate(day1)
        assertEquals(listOf(ProteinEntryId("early"), ProteinEntryId("late")), day1Entries.map { it.id })
        assertEquals(1, repo.getEntriesForDate(day2).size)

        assertTrue(repo.deleteEntry(ProteinEntryId("early")))
        assertFalse(repo.deleteEntry(ProteinEntryId("early")))
        assertEquals(listOf(ProteinEntryId("late")), repo.getEntriesForDate(day1).map { it.id })
    }

    @Test
    fun jwtAuthRejectsDuplicateRegistrationWrongPasswordAndTamperedTokens() = testApplication {
        application {
            module(
                jwtConfig = testJwtConfig,
                userRepository = InMemoryUserRepository(),
            )
        }
        val client = createClient {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }

        val first = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("ana@gymloop.app", "SecurePass99!"))
        }
        assertEquals(HttpStatusCode.Created, first.status)
        val validToken = first.body<AuthResponse>().token

        val duplicate = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("ana@gymloop.app", "SecurePass99!"))
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)

        val wrongPass = client.post("/api/v1/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest("ana@gymloop.app", "WrongPassword1!"))
        }
        assertEquals(HttpStatusCode.Unauthorized, wrongPass.status)

        val tampered = client.get("/api/v1/auth/me") {
            header(HttpHeaders.Authorization, "Bearer ${validToken}tampered")
        }
        assertEquals(HttpStatusCode.Unauthorized, tampered.status)
    }
}
