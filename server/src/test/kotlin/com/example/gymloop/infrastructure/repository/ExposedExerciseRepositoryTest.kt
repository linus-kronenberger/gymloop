package com.example.gymloop.infrastructure.repository

import com.example.gymloop.domain.model.Exercise
import com.example.gymloop.domain.model.ExerciseId
import com.example.gymloop.domain.model.ExerciseName
import com.example.gymloop.domain.model.PersonalRecord
import com.example.gymloop.domain.model.ProgressTrend
import com.example.gymloop.domain.model.Repetitions
import com.example.gymloop.domain.model.WeightKg
import com.example.gymloop.infrastructure.database.PostgresTestSupport
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ExposedExerciseRepositoryTest {

    private val repository = ExposedExerciseRepository()

    @Before
    fun setUp() {
        PostgresTestSupport.resetDatabase()
    }

    @Test
    fun `save and find exercises in PostgreSQL`() = runBlocking {
        val benchId = ExerciseId("bench-press")
        val squatId = ExerciseId("squat")

        val savedBench = repository.saveExercise(Exercise(benchId, ExerciseName("Bench Press")))
        repository.saveExercise(Exercise(squatId, ExerciseName("Back Squat")))

        assertEquals("bench-press", savedBench.id.value)
        assertEquals("Bench Press", savedBench.name.value)

        val found = repository.findExerciseById(benchId)
        assertNotNull(found)
        assertEquals("Bench Press", found.name.value)
        assertTrue(found.records.isEmpty())

        val all = repository.findAllExercises()
        assertEquals(2, all.size)
        assertEquals(setOf("Bench Press", "Back Squat"), all.map { it.name.value }.toSet())
    }

    @Test
    fun `update exercise name preserves existing personal records`() = runBlocking {
        val exerciseId = ExerciseId("squat")
        repository.saveExercise(Exercise(exerciseId, ExerciseName("Squats")))
        repository.addPersonalRecord(
            PersonalRecord("r1", exerciseId, WeightKg(100.0), Repetitions(5), Instant.fromEpochMilliseconds(1_000_000))
        )

        val updated = repository.saveExercise(Exercise(exerciseId, ExerciseName("Barbell Back Squat")))
        assertEquals("Barbell Back Squat", updated.name.value)

        val found = repository.findExerciseById(exerciseId)
        assertNotNull(found)
        assertEquals("Barbell Back Squat", found.name.value)
        assertEquals(1, found.records.size)
        assertEquals(100.0, found.records.first().weight.value)
    }

    @Test
    fun `records inserted out of order are returned chronologically and compute BETTER, SAME, WORSE trends`() = runBlocking {
        val exerciseId = ExerciseId("deadlift")
        repository.saveExercise(Exercise(exerciseId, ExerciseName("Conventional Deadlift")))

        val t1 = Instant.fromEpochMilliseconds(1_000_000)
        val t2 = Instant.fromEpochMilliseconds(2_000_000)
        val t3 = Instant.fromEpochMilliseconds(3_000_000)
        val t4 = Instant.fromEpochMilliseconds(4_000_000)

        // Insert out of chronological order to verify PostgreSQL ordering
        repository.addPersonalRecord(PersonalRecord("r2", exerciseId, WeightKg(150.0), Repetitions(5), t2))
        repository.addPersonalRecord(PersonalRecord("r1", exerciseId, WeightKg(140.0), Repetitions(5), t1))

        val recordsAfterTwo = repository.findRecordsForExercise(exerciseId)
        assertEquals(listOf("r1", "r2"), recordsAfterTwo.map { it.id })
        assertEquals(ProgressTrend.BETTER, repository.findExerciseById(exerciseId)?.progressTrend)

        // Same performance -> SAME
        repository.addPersonalRecord(PersonalRecord("r3", exerciseId, WeightKg(150.0), Repetitions(5), t3))
        assertEquals(ProgressTrend.SAME, repository.findExerciseById(exerciseId)?.progressTrend)

        // Lower performance -> WORSE
        repository.addPersonalRecord(PersonalRecord("r4", exerciseId, WeightKg(135.0), Repetitions(5), t4))
        val exercise = repository.findExerciseById(exerciseId)
        assertNotNull(exercise)
        assertEquals(4, exercise.records.size)
        assertEquals(ProgressTrend.WORSE, exercise.progressTrend)
    }

    @Test
    fun `deleting exercise cascades to personal records in PostgreSQL`() = runBlocking {
        val exerciseId = ExerciseId("overhead-press")
        val otherId = ExerciseId("pull-up")
        repository.saveExercise(Exercise(exerciseId, ExerciseName("Overhead Press")))
        repository.saveExercise(Exercise(otherId, ExerciseName("Pull-Up")))

        repository.addPersonalRecord(
            PersonalRecord("ohp-1", exerciseId, WeightKg(60.0), Repetitions(5), Instant.fromEpochMilliseconds(1_000))
        )
        repository.addPersonalRecord(
            PersonalRecord("pu-1", otherId, WeightKg(20.0), Repetitions(10), Instant.fromEpochMilliseconds(2_000))
        )

        assertTrue(repository.deleteExercise(exerciseId))
        assertFalse(repository.deleteExercise(exerciseId))

        assertNull(repository.findExerciseById(exerciseId))
        assertTrue(repository.findRecordsForExercise(exerciseId).isEmpty())

        // Other exercise and its records remain untouched
        val other = repository.findExerciseById(otherId)
        assertNotNull(other)
        assertEquals(1, other.records.size)
    }

    @Test
    fun `adding personal record for unknown exercise throws IllegalArgumentException`(): Unit = runBlocking {
        val unknownId = ExerciseId("does-not-exist")
        val record = PersonalRecord(
            id = "orphan-1",
            exerciseId = unknownId,
            weight = WeightKg(80.0),
            repetitions = Repetitions(8),
            recordedAt = Instant.fromEpochMilliseconds(1_000)
        )

        assertFailsWith<IllegalArgumentException> {
            repository.addPersonalRecord(record)
        }
    }
}
