package com.example.gymloop.domain.auth

import kotlin.jvm.JvmInline

@JvmInline
value class UserId(val value: String) {
    init {
        require(value.isNotBlank()) { "UserId must not be blank" }
    }
}

@JvmInline
value class Email private constructor(val value: String) {
    init {
        require(EMAIL_REGEX.matches(value)) { "Invalid email format" }
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun parse(raw: String): AuthResult<Email> {
            val normalized = raw.trim().lowercase()
            return if (EMAIL_REGEX.matches(normalized)) {
                AuthResult.Success(Email(normalized))
            } else {
                AuthResult.Failure(AuthError.InvalidEmail("Bitte eine gültige E-Mail-Adresse eingeben."))
            }
        }

        fun of(raw: String): Email {
            val normalized = raw.trim().lowercase()
            require(EMAIL_REGEX.matches(normalized)) { "Invalid email format: $raw" }
            return Email(normalized)
        }
    }
}

@JvmInline
value class RawPassword private constructor(val value: String) {
    init {
        require(value.isNotBlank()) { "Password must not be blank" }
        require(value.length >= MIN_LENGTH) { "Password must be at least $MIN_LENGTH characters long" }
    }

    companion object {
        const val MIN_LENGTH = 8

        fun parse(raw: String): AuthResult<RawPassword> {
            return when {
                raw.isBlank() -> AuthResult.Failure(
                    AuthError.WeakPassword("Passwort darf nicht leer sein.")
                )
                raw.length < MIN_LENGTH -> AuthResult.Failure(
                    AuthError.WeakPassword("Passwort muss mindestens $MIN_LENGTH Zeichen lang sein.")
                )
                else -> AuthResult.Success(RawPassword(raw))
            }
        }

        fun of(raw: String): RawPassword = RawPassword(raw)
    }
}

@JvmInline
value class PasswordHash(val value: String) {
    init {
        require(value.isNotBlank()) { "PasswordHash must not be blank" }
    }
}

@JvmInline
value class AuthToken(val value: String) {
    init {
        require(value.isNotBlank()) { "AuthToken must not be blank" }
    }
}
