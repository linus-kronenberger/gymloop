package com.example.gymloop

import com.example.gymloop.infrastructure.persistence.DatabaseFactory
import com.example.gymloop.infrastructure.persistence.ExercisesTable
import com.example.gymloop.infrastructure.persistence.PersonalRecordsTable
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.transactions.transaction
import org.testcontainers.containers.PostgreSQLContainer

object PostgresTestSupport {

    private var container: PostgreSQLContainer<*>? = null

    val database: Database by lazy {
        val cfg = resolveConfig()
        DatabaseFactory.init(
            jdbcUrl = cfg.jdbcUrl,
            user = cfg.user,
            password = cfg.password,
            driverClassName = "org.postgresql.Driver"
        )
    }

    fun resetDatabase() {
        val db = database
        transaction(db) {
            exec("TRUNCATE TABLE ${PersonalRecordsTable.tableName}, ${ExercisesTable.tableName} CASCADE")
        }
    }

    private fun resolveConfig(): JdbcConfig {
        val envUrl = System.getenv("TEST_DATABASE_URL")?.takeIf { it.isNotBlank() }
        if (envUrl != null) {
            return JdbcConfig(
                jdbcUrl = envUrl,
                user = System.getenv("TEST_DATABASE_USER")
                    ?: System.getenv("POSTGRES_USER")
                    ?: "gymloop",
                password = System.getenv("TEST_DATABASE_PASSWORD")
                    ?: System.getenv("POSTGRES_PASSWORD")
                    ?: "gymloop"
            )
        }

        val pg = PostgreSQLContainer("postgres:16-alpine").apply {
            withDatabaseName("gymloop_test")
            withUsername("gymloop")
            withPassword("gymloop")
            start()
        }
        container = pg
        Runtime.getRuntime().addShutdownHook(Thread {
            runCatching { pg.stop() }
        })
        return JdbcConfig(
            jdbcUrl = pg.jdbcUrl,
            user = pg.username,
            password = pg.password
        )
    }

    private data class JdbcConfig(
        val jdbcUrl: String,
        val user: String,
        val password: String
    )
}
