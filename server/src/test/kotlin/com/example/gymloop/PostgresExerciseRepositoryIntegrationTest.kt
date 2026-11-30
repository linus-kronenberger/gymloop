package com.example.gymloop

import com.example.gymloop.domain.DomainError
import com.example.gymloop.domain.DomainException
import com.example.gymloop.domain.ExerciseId
import com.example.gymloop.domain.ExerciseName
import com.example.gymloop.domain.ProgressTrend
import com.example.gymloop.domain.Repetitions
import com.example.gymloop.domain.WeightKg
import com.example.gymloop.infrastructure.persistence.ExercisesTable
import com.example.gymloop.infrastructure.persistence.PersonalRecordsTable
import com.example.gymloop.infrastructure.persistence.PostgresExerciseRepository
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Instant
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PostgresExerciseRepositoryIntegrationTest {

    private lateinit var repository: PostgresExerciseRepository

    @BeforeTest
    fun setUp() {
        PostgresTestSupport.resetDatabase()
        repository = PostgresExerciseRepository(PostgresTestSupport.database)
    }

    @Test
    fun `create and list exercises sorted alphabetically in PostgreSQL`() = runBlocking {
        repository.createExercise(ExerciseName.of("Kreuzheben"))
        repository.createExercise(ExerciseName.of("Bankdrücken"))
        repository.createExercise(ExerciseName.of("Kniebeuge"))

        val listed = repository.listExercises()
        assertEquals(listOf("Bankdrücken", "Kniebeuge", "Kreuzheben"), listed.map { it.name.value })
        listed.forEach { exercise ->
            assertEquals(ProgressTrend.INSUFFICIENT_DATA, exercise.latestTrend())
            assertEquals(0, exercise.records.size)
        }
    }

    @Test
    fun `duplicate exercise name throws DuplicateExerciseName`() = runBlocking {
        repository.createExercise(ExerciseName.of("Bankdrücken"))

        val ex = assertFailsWith<DomainException> {
            repository.createExercise(ExerciseName.of("Bankdrücken"))
        }
        assertIs<DomainError.DuplicateExerciseName>(ex.error)
        assertEquals(1, repository.listExercises().size)
    }

    @Test
    fun `records inserted out of order are returned chronologically with accurate trends`() = runBlocking {
        val exercise = repository.createExercise(ExerciseName.of("Schulterdrücken"))

        val t1 = Instant.parse("2026-01-01T10:00:00Z")
        val t2 = Instant.parse("2026-01-08T10:00:00Z")
        val t3 = Instant.parse("2026-01-15T10:00:00Z")
        val t4 = Instant.parse("2026-01-22T10:00:00Z")

        // Insert t2 before t1 to verify ORDER BY recorded_at ASC in PostgreSQL
        repository.addRecord(exercise.id, WeightKg(60.0), Repetitions(8), t2) // volume 480
        repository.addRecord(exercise.id, WeightKg(55.0), Repetitions(8), t1) // volume 440

        val afterTwo = repository.getExercise(exercise.id)
        assertNotNull(afterTwo)
        assertEquals(listOf(t1, t2), afterTwo.records.map { it.recordedAt })
        assertEquals(ProgressTrend.BETTER, afterTwo.latestTrend())

        // Same volume -> SAME
        repository.addRecord(exercise.id, WeightKg(60.0), Repetitions(8), t3) // volume 480
        val afterThree = repository.getExercise(exercise.id)
        assertNotNull(afterThree)
        assertEquals(ProgressTrend.SAME, afterThree.latestTrend())

        // Lower volume -> WORSE
        repository.addRecord(exercise.id, WeightKg(50.0), Repetitions(8), t4) // volume 400
        val afterFour = repository.getExercise(exercise.id)
        assertNotNull(afterFour)
        assertEquals(4, afterFour.records.size)
        assertEquals(ProgressTrend.WORSE, afterFour.latestTrend())
    }

    @Test
    fun `getExercise returns null and addRecord throws ExerciseNotFound for unknown id`(): Unit = runBlocking {
        val unknownId = ExerciseId("non-existent-id")
        assertNull(repository.getExercise(unknownId))

        val ex = assertFailsWith<DomainException> {
            repository.addRecord(
                exerciseId = unknownId,
                weightKg = WeightKg(80.0),
                repetitions = Repetitions(5),
                recordedAt = Instant.parse("2026-01-01T10:00:00Z")
            )
        }
        assertIs<DomainError.ExerciseNotFound>(ex.error)
    }

    @Test
    fun `deleting exercise row in PostgreSQL cascades to personal records`() = runBlocking {
        val exercise = repository.createExercise(ExerciseName.of("Klimmzüge"))
        repository.addRecord(
            exerciseId = exercise.id,
            weightKg = WeightKg(20.0),
            repetitions = Repetitions(10),
            recordedAt = Instant.parse("2026-01-01T10:00:00Z")
        )

        val remainingRecords = transaction(PostgresTestSupport.database) {
            ExercisesTable.deleteWhere { ExercisesTable.id eq exercise.id.value }
            PersonalRecordsTable.selectAll()
                .where { PersonalRecordsTable.exerciseId eq exercise.id.value }
                .count()
        }
        assertEquals(0L, remainingRecords)
    }
}
