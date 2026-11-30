package com.example.gymloop.protein.domain

import kotlin.jvm.JvmInline
import kotlin.math.max
import kotlin.math.round

/**
 * Non-negative protein amount in grams.
 * Enforces finite, realistic bounds at the value-object boundary.
 */
@JvmInline
value class ProteinGrams(val value: Double) : Comparable<ProteinGrams> {
    init {
        require(value.isFinite()) { "Protein amount must be a finite number." }
        require(value >= 0.0) { "Protein amount cannot be negative: $value" }
        require(value <= MAX_GRAMS) { "Protein amount exceeds maximum allowed value ($MAX_GRAMS g): $value" }
    }

    operator fun plus(other: ProteinGrams): ProteinGrams =
        ProteinGrams(roundToTenth(value + other.value))

    fun remainingTowards(target: ProteinGrams): ProteinGrams =
        ProteinGrams(roundToTenth(max(0.0, target.value - value)))

    fun excessOver(target: ProteinGrams): ProteinGrams =
        ProteinGrams(roundToTenth(max(0.0, value - target.value)))

    override fun compareTo(other: ProteinGrams): Int = value.compareTo(other.value)

    companion object {
        const val MAX_GRAMS: Double = 10_000.0
        val ZERO: ProteinGrams = ProteinGrams(0.0)

        private fun roundToTenth(raw: Double): Double = round(raw * 10.0) / 10.0
    }
}

/**
 * Unique identifier for a logged protein intake entry.
 */
@JvmInline
value class ProteinEntryId(val value: String) {
    init {
        require(value.isNotBlank()) { "ProteinEntryId must not be blank." }
    }
}

/**
 * Human-readable label for a protein intake (e.g. "Protein-Shake", "Frühstück").
 */
@JvmInline
value class MealLabel(val value: String) {
    init {
        val trimmed = value.trim()
        require(trimmed.isNotEmpty()) { "MealLabel must not be blank." }
        require(trimmed.length <= MAX_LENGTH) { "MealLabel must not exceed $MAX_LENGTH characters." }
    }

    val normalized: String
        get() = value.trim()

    companion object {
        const val MAX_LENGTH: Int = 80
    }
}

/**
 * Calendar date in strict ISO-8601 format (YYYY-MM-DD).
 */
@JvmInline
value class TrackingDate(val isoDate: String) : Comparable<TrackingDate> {
    init {
        require(isValidIsoDate(isoDate)) {
            "TrackingDate must be a valid ISO-8601 date (YYYY-MM-DD): '$isoDate'"
        }
    }

    val year: Int get() = isoDate.substring(0, 4).toInt()
    val month: Int get() = isoDate.substring(5, 7).toInt()
    val day: Int get() = isoDate.substring(8, 10).toInt()

    fun previousDay(): TrackingDate {
        var y = year
        var m = month
        var d = day - 1
        if (d < 1) {
            m -= 1
            if (m < 1) {
                m = 12
                y -= 1
            }
            d = daysInMonth(y, m)
        }
        return of(y, m, d)
    }

    fun nextDay(): TrackingDate {
        var y = year
        var m = month
        var d = day + 1
        if (d > daysInMonth(y, m)) {
            d = 1
            m += 1
            if (m > 12) {
                m = 1
                y += 1
            }
        }
        return of(y, m, d)
    }

    override fun compareTo(other: TrackingDate): Int = isoDate.compareTo(other.isoDate)

    companion object {
        fun of(year: Int, month: Int, day: Int): TrackingDate {
            val y = year.toString().padStart(4, '0')
            val m = month.toString().padStart(2, '0')
            val d = day.toString().padStart(2, '0')
            return TrackingDate("$y-$m-$d")
        }

        fun isValidIsoDate(raw: String): Boolean {
            if (raw.length != 10 || raw[4] != '-' || raw[7] != '-') return false
            val year = raw.substring(0, 4).toIntOrNull() ?: return false
            val month = raw.substring(5, 7).toIntOrNull() ?: return false
            val day = raw.substring(8, 10).toIntOrNull() ?: return false
            if (year !in 1970..9999) return false
            if (month !in 1..12) return false
            return day in 1..daysInMonth(year, month)
        }

        internal fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 0
        }

        internal fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }
}

/**
 * Timestamp represented as milliseconds since the Unix epoch.
 */
@JvmInline
value class EpochMillis(val value: Long) : Comparable<EpochMillis> {
    init {
        require(value >= 0L) { "EpochMillis must not be negative: $value" }
    }

    override fun compareTo(other: EpochMillis): Int = value.compareTo(other.value)
}
