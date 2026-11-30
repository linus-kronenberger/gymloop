package com.example.gymloop.domain.auth

interface UserRepository {
    suspend fun findByEmail(email: Email): User?
    suspend fun findById(id: UserId): User?
    suspend fun save(user: User): User
}

interface PasswordHasher {
    fun hash(password: RawPassword): PasswordHash
    fun verify(password: RawPassword, hash: PasswordHash): Boolean
}

interface TokenProvider {
    fun generateToken(user: User): AuthToken
}

interface UserIdGenerator {
    fun nextId(): UserId
}

interface TokenStorage {
    fun getToken(): AuthToken?
    fun saveToken(token: AuthToken)
    fun clearToken()
}

interface AuthGateway {
    suspend fun register(email: Email, password: RawPassword): AuthResult<AuthSession>
    suspend fun login(email: Email, password: RawPassword): AuthResult<AuthSession>
    suspend fun fetchCurrentUser(): AuthResult<AuthenticatedUser>
    fun logout()
}
