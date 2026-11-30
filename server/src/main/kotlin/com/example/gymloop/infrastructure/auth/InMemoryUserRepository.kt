package com.example.gymloop.infrastructure.auth

import com.example.gymloop.domain.auth.Email
import com.example.gymloop.domain.auth.User
import com.example.gymloop.domain.auth.UserId
import com.example.gymloop.domain.auth.UserIdGenerator
import com.example.gymloop.domain.auth.UserRepository
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class UuidUserIdGenerator : UserIdGenerator {
    override fun nextId(): UserId = UserId(UUID.randomUUID().toString())
}

class InMemoryUserRepository : UserRepository {
    private val usersById = ConcurrentHashMap<UserId, User>()
    private val usersByEmail = ConcurrentHashMap<Email, User>()

    override suspend fun findByEmail(email: Email): User? = usersByEmail[email]

    override suspend fun findById(id: UserId): User? = usersById[id]

    override suspend fun save(user: User): User {
        usersById[user.id] = user
        usersByEmail[user.email] = user
        return user
    }
}
