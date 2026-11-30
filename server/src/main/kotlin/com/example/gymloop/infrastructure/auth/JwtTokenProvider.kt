package com.example.gymloop.infrastructure.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.example.gymloop.domain.auth.AuthToken
import com.example.gymloop.domain.auth.TokenProvider
import com.example.gymloop.domain.auth.User
import java.util.Date

class JwtTokenProvider(
    private val config: JwtConfig,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : TokenProvider {

    private val algorithm: Algorithm = Algorithm.HMAC256(config.secret)

    override fun generateToken(user: User): AuthToken {
        val issuedAt = nowMillis()
        val expiresAt = issuedAt + config.expirationMillis
        val token = JWT.create()
            .withIssuer(config.issuer)
            .withAudience(config.audience)
            .withSubject(user.id.value)
            .withClaim(JwtConfig.CLAIM_USER_ID, user.id.value)
            .withClaim(JwtConfig.CLAIM_EMAIL, user.email.value)
            .withIssuedAt(Date(issuedAt))
            .withExpiresAt(Date(expiresAt))
            .sign(algorithm)
        return AuthToken(token)
    }

    fun verifier(): JWTVerifier = JWT
        .require(algorithm)
        .withIssuer(config.issuer)
        .withAudience(config.audience)
        .build()
}
