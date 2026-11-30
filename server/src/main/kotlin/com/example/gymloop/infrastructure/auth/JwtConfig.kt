package com.example.gymloop.infrastructure.auth

data class JwtConfig(
    val secret: String,
    val issuer: String,
    val audience: String,
    val realm: String,
    val expirationMillis: Long,
) {
    init {
        require(secret.length >= 32) { "JWT secret must be at least 32 characters long" }
        require(issuer.isNotBlank()) { "JWT issuer must not be blank" }
        require(audience.isNotBlank()) { "JWT audience must not be blank" }
        require(realm.isNotBlank()) { "JWT realm must not be blank" }
        require(expirationMillis > 0L) { "JWT expiration must be positive" }
    }

    companion object {
        const val AUTH_JWT_NAME = "auth-jwt"
        const val CLAIM_USER_ID = "userId"
        const val CLAIM_EMAIL = "email"

        private const val DEFAULT_DEV_SECRET = "gymloop-dev-secret-change-in-production-2026"
        private const val DEFAULT_ISSUER = "gymloop-api"
        private const val DEFAULT_AUDIENCE = "gymloop-clients"
        private const val DEFAULT_REALM = "gymloop"
        private const val DEFAULT_EXPIRATION_MS = 24L * 60L * 60L * 1000L // 24 hours

        fun fromEnvironment(env: Map<String, String> = System.getenv()): JwtConfig = JwtConfig(
            secret = env["JWT_SECRET"]?.takeIf { it.isNotBlank() } ?: DEFAULT_DEV_SECRET,
            issuer = env["JWT_ISSUER"]?.takeIf { it.isNotBlank() } ?: DEFAULT_ISSUER,
            audience = env["JWT_AUDIENCE"]?.takeIf { it.isNotBlank() } ?: DEFAULT_AUDIENCE,
            realm = env["JWT_REALM"]?.takeIf { it.isNotBlank() } ?: DEFAULT_REALM,
            expirationMillis = env["JWT_EXPIRATION_MS"]?.toLongOrNull() ?: DEFAULT_EXPIRATION_MS,
        )
    }
}
