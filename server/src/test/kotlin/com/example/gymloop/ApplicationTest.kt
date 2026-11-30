package com.example.gymloop

import com.example.gymloop.infrastructure.database.PostgresTestSupport
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.*

class ApplicationTest {

    @Test
    fun testRootAndHealth() = testApplication {
        PostgresTestSupport.resetDatabase()
        application {
            module(initDatabase = false)
        }
        val rootResponse = client.get("/")
        assertEquals(HttpStatusCode.OK, rootResponse.status)
        assertEquals("Hello, Ktor!", rootResponse.bodyAsText())

        val healthResponse = client.get("/health")
        assertEquals(HttpStatusCode.OK, healthResponse.status)
        assertEquals("OK", healthResponse.bodyAsText())
    }
}