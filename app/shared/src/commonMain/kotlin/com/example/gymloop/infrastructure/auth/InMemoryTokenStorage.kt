package com.example.gymloop.infrastructure.auth

import com.example.gymloop.domain.auth.AuthToken
import com.example.gymloop.domain.auth.TokenStorage

class InMemoryTokenStorage : TokenStorage {
    private var currentToken: AuthToken? = null

    override fun getToken(): AuthToken? = currentToken

    override fun saveToken(token: AuthToken) {
        currentToken = token
    }

    override fun clearToken() {
        currentToken = null
    }
}
