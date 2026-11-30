package com.example.gymloop

import com.example.gymloop.infrastructure.persistence.PostgresExerciseRepository
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest {

    @BeforeTest
    fun setUp() {
        PostgresTestSupport.resetDatabase()
    }

    @Test
    fun `health endpoint responds OK with PostgreSQL backing`() = testApplication {
        application {
            module(PostgresExerciseRepository(PostgresTestSupport.database))
        }
        val response = client.get("/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("OK", response.bodyAsText())
    }
}
