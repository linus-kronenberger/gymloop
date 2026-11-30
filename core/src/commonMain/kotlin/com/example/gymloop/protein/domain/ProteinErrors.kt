package com.example.gymloop.protein.domain

/**
 * Explicit domain errors for protein tracking operations.
 */
sealed interface ProteinDomainError {
    val message: String

    data class InvalidProteinAmount(val rawValue: Double) : ProteinDomainError {
        override val message: String =
            "Proteinmenge muss größer als 0 g und höchstens ${ProteinGrams.MAX_GRAMS.toInt()} g sein (erhalten: $rawValue)."
    }

    data class InvalidMealLabel(val reason: String) : ProteinDomainError {
        override val message: String = reason
    }

    data class InvalidTrackingDate(val rawValue: String) : ProteinDomainError {
        override val message: String =
            "Ungültiges Datum '$rawValue'. Erwartetes Format: YYYY-MM-DD."
    }

    data class EntryNotFound(val entryId: ProteinEntryId) : ProteinDomainError {
        override val message: String =
            "Proteineintrag '${entryId.value}' wurde nicht gefunden."
    }

    data class DuplicateEntryId(val entryId: ProteinEntryId) : ProteinDomainError {
        override val message: String =
            "Proteineintrag '${entryId.value}' existiert bereits."
    }
}

/**
 * Type-safe domain result wrapper avoiding null-hacks and unchecked exceptions across boundaries.
 */
sealed interface DomainResult<out T> {
    data class Success<T>(val value: T) : DomainResult<T>
    data class Failure(val error: ProteinDomainError) : DomainResult<Nothing>
}
