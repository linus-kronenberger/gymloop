package com.example.gymloop.infrastructure.database

import com.example.gymloop.infrastructure.database.tables.ExercisesTable
import com.example.gymloop.infrastructure.database.tables.PersonalRecordsTable
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.testcontainers.containers.PostgreSQLContainer

object PostgresTestSupport {

    private var externalConfig: JdbcConfig? = null
    private var container: PostgreSQLContainer<*>? = null

    val database: Database by lazy {
        val cfg = resolveConfig()
        DatabaseFactory.init(
            jdbcUrl = cfg.jdbcUrl,
            driverClassName = "org.postgresql.Driver",
            user = cfg.user,
            password = cfg.password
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
            val cfg = JdbcConfig(
                jdbcUrl = envUrl,
                user = System.getenv("TEST_DATABASE_USER")
                    ?: System.getenv("DATABASE_USER")
                    ?: "gymloop",
                password = System.getenv("TEST_DATABASE_PASSWORD")
                    ?: System.getenv("DATABASE_PASSWORD")
                    ?: "gymloop_password"
            )
            externalConfig = cfg
            return cfg
        }

        val pg = PostgreSQLContainer("postgres:16-alpine").apply {
            withDatabaseName("gymloop_test")
            withUsername("gymloop")
            withPassword("gymloop_password")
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
