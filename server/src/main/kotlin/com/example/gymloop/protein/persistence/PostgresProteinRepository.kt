package com.example.gymloop.protein.persistence

import com.example.gymloop.protein.domain.EpochMillis
import com.example.gymloop.protein.domain.MealLabel
import com.example.gymloop.protein.domain.ProteinEntry
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinGoal
import com.example.gymloop.protein.domain.ProteinGrams
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.domain.TrackingDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager

/**
 * PostgreSQL-backed [ProteinRepository] storing daily protein goals and time-stamped intake entries.
 */
class PostgresProteinRepository(
    private val jdbcUrl: String,
    private val user: String,
    private val password: String,
) : ProteinRepository {

    init {
        initializeSchema()
    }

    private fun openConnection(): Connection =
        DriverManager.getConnection(jdbcUrl, user, password)

    private fun initializeSchema() {
        openConnection().use { connection ->
            connection.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE IF NOT EXISTS protein_goals (
                        id SMALLINT PRIMARY KEY CHECK (id = 1),
                        daily_target_grams DOUBLE PRECISION NOT NULL CHECK (daily_target_grams > 0),
                        updated_at_epoch_millis BIGINT NOT NULL CHECK (updated_at_epoch_millis >= 0)
                    );
                    """.trimIndent(),
                )
                stmt.execute(
                    """
                    CREATE TABLE IF NOT EXISTS protein_entries (
                        id VARCHAR(64) PRIMARY KEY,
                        tracking_date VARCHAR(10) NOT NULL,
                        amount_grams DOUBLE PRECISION NOT NULL CHECK (amount_grams > 0),
                        meal_label VARCHAR(80) NOT NULL,
                        recorded_at_epoch_millis BIGINT NOT NULL CHECK (recorded_at_epoch_millis >= 0)
                    );
                    """.trimIndent(),
                )
                stmt.execute(
                    """
                    CREATE INDEX IF NOT EXISTS idx_protein_entries_tracking_date
                        ON protein_entries (tracking_date, recorded_at_epoch_millis);
                    """.trimIndent(),
                )
            }
        }
    }

    override suspend fun getGoal(): ProteinGoal? = withContext(Dispatchers.IO) {
        openConnection().use { connection ->
            connection.prepareStatement(
                "SELECT daily_target_grams, updated_at_epoch_millis FROM protein_goals WHERE id = 1",
            ).use { stmt ->
                stmt.executeQuery().use { rs ->
                    if (!rs.next()) return@withContext null
                    ProteinGoal(
                        dailyTarget = ProteinGrams(rs.getDouble("daily_target_grams")),
                        updatedAt = EpochMillis(rs.getLong("updated_at_epoch_millis")),
                    )
                }
            }
        }
    }

    override suspend fun saveGoal(goal: ProteinGoal): ProteinGoal = withContext(Dispatchers.IO) {
        openConnection().use { connection ->
            val updatedRows = connection.prepareStatement(
                """
                UPDATE protein_goals
                SET daily_target_grams = ?, updated_at_epoch_millis = ?
                WHERE id = 1
                """.trimIndent(),
            ).use { stmt ->
                stmt.setDouble(1, goal.dailyTarget.value)
                stmt.setLong(2, goal.updatedAt.value)
                stmt.executeUpdate()
            }
            if (updatedRows == 0) {
                connection.prepareStatement(
                    """
                    INSERT INTO protein_goals (id, daily_target_grams, updated_at_epoch_millis)
                    VALUES (1, ?, ?)
                    """.trimIndent(),
                ).use { stmt ->
                    stmt.setDouble(1, goal.dailyTarget.value)
                    stmt.setLong(2, goal.updatedAt.value)
                    stmt.executeUpdate()
                }
            }
        }
        goal
    }

    override suspend fun getEntriesForDate(date: TrackingDate): List<ProteinEntry> =
        withContext(Dispatchers.IO) {
            openConnection().use { connection ->
                connection.prepareStatement(
                    """
                    SELECT id, tracking_date, amount_grams, meal_label, recorded_at_epoch_millis
                    FROM protein_entries
                    WHERE tracking_date = ?
                    ORDER BY recorded_at_epoch_millis ASC
                    """.trimIndent(),
                ).use { stmt ->
                    stmt.setString(1, date.isoDate)
                    stmt.executeQuery().use { rs ->
                        val result = mutableListOf<ProteinEntry>()
                        while (rs.next()) {
                            result.add(
                                ProteinEntry(
                                    id = ProteinEntryId(rs.getString("id")),
                                    date = TrackingDate(rs.getString("tracking_date")),
                                    amount = ProteinGrams(rs.getDouble("amount_grams")),
                                    label = MealLabel(rs.getString("meal_label")),
                                    recordedAt = EpochMillis(rs.getLong("recorded_at_epoch_millis")),
                                ),
                            )
                        }
                        result
                    }
                }
            }
        }

    override suspend fun addEntry(entry: ProteinEntry): ProteinEntry = withContext(Dispatchers.IO) {
        openConnection().use { connection ->
            connection.prepareStatement(
                """
                INSERT INTO protein_entries (id, tracking_date, amount_grams, meal_label, recorded_at_epoch_millis)
                VALUES (?, ?, ?, ?, ?)
                """.trimIndent(),
            ).use { stmt ->
                stmt.setString(1, entry.id.value)
                stmt.setString(2, entry.date.isoDate)
                stmt.setDouble(3, entry.amount.value)
                stmt.setString(4, entry.label.normalized)
                stmt.setLong(5, entry.recordedAt.value)
                stmt.executeUpdate()
            }
        }
        entry
    }

    override suspend fun deleteEntry(entryId: ProteinEntryId): Boolean = withContext(Dispatchers.IO) {
        openConnection().use { connection ->
            connection.prepareStatement(
                "DELETE FROM protein_entries WHERE id = ?",
            ).use { stmt ->
                stmt.setString(1, entryId.value)
                stmt.executeUpdate() > 0
            }
        }
    }
}
