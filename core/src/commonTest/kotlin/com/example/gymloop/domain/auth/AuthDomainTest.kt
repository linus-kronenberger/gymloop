package com.example.gymloop.domain.auth

import com.example.gymloop.application.auth.GetCurrentUserUseCase
import com.example.gymloop.application.auth.LoginUserUseCase
import com.example.gymloop.application.auth.RegisterUserUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class AuthDomainTest {

    @Test
    fun valueObjectsRejectBlankOrInvalidInputs() {
        assertFailsWith<IllegalArgumentException> { UserId("   ") }
        assertFailsWith<IllegalArgumentException> { PasswordHash("") }
        assertFailsWith<IllegalArgumentException> { AuthToken(" ") }
        assertFailsWith<IllegalArgumentException> { Email.of("not-an-email") }
        assertFailsWith<IllegalArgumentException> { RawPassword.of("short") }
    }

    @Test
    fun emailNormalizesTrimAndCase() {
        val result = Email.parse("  Max.Mustermann@Example.COM  ")
        val success = assertIs<AuthResult.Success<Email>>(result)
        assertEquals("max.mustermann@example.com", success.value.value)
    }

    @Test
    fun registerUserSucceedsAndReturnsJwtSession() = runTest {
        val repo = FakeUserRepository()
        val useCase = RegisterUserUseCase(
            userRepository = repo,
            passwordHasher = FakePasswordHasher(),
            tokenProvider = FakeTokenProvider(),
            userIdGenerator = FakeUserIdGenerator(),
        )

        val result = useCase("  Athlete@GymLoop.de ", "SuperSecret123")
        val session = assertIs<AuthResult.Success<AuthSession>>(result).value

        assertEquals(UserId("user-1"), session.user.id)
        assertEquals(Email.of("athlete@gymloop.de"), session.user.email)
        assertEquals(AuthToken("token-for-user-1"), session.token)
    }

    @Test
    fun registerUserRejectsDuplicateEmail() = runTest {
        val repo = FakeUserRepository()
        val useCase = RegisterUserUseCase(
            userRepository = repo,
            passwordHasher = FakePasswordHasher(),
            tokenProvider = FakeTokenProvider(),
            userIdGenerator = FakeUserIdGenerator(),
        )

        assertIs<AuthResult.Success<AuthSession>>(useCase("athlete@gymloop.de", "SuperSecret123"))
        val duplicate = useCase("ATHLETE@gymloop.de", "AnotherSecret123")

        val failure = assertIs<AuthResult.Failure>(duplicate)
        assertEquals(AuthError.EmailAlreadyRegistered, failure.error)
    }

    @Test
    fun registerUserRejectsInvalidEmailAndWeakPassword() = runTest {
        val useCase = RegisterUserUseCase(
            userRepository = FakeUserRepository(),
            passwordHasher = FakePasswordHasher(),
            tokenProvider = FakeTokenProvider(),
            userIdGenerator = FakeUserIdGenerator(),
        )

        val badEmail = assertIs<AuthResult.Failure>(useCase("invalid", "SuperSecret123"))
        assertIs<AuthError.InvalidEmail>(badEmail.error)

        val weakPassword = assertIs<AuthResult.Failure>(useCase("athlete@gymloop.de", "1234567"))
        assertIs<AuthError.WeakPassword>(weakPassword.error)
    }

    @Test
    fun loginUserVerifiesCredentialsAndReturnsSession() = runTest {
        val repo = FakeUserRepository()
        val hasher = FakePasswordHasher()
        val tokens = FakeTokenProvider()
        val register = RegisterUserUseCase(repo, hasher, tokens, FakeUserIdGenerator())
        val login = LoginUserUseCase(repo, hasher, tokens)

        register("athlete@gymloop.de", "SuperSecret123")

        val success = assertIs<AuthResult.Success<AuthSession>>(
            login("  ATHLETE@GYMLOOP.DE ", "SuperSecret123")
        )
        assertEquals(AuthToken("token-for-user-1"), success.value.token)

        val wrongPassword = assertIs<AuthResult.Failure>(
            login("athlete@gymloop.de", "WrongPassword123")
        )
        assertEquals(AuthError.InvalidCredentials, wrongPassword.error)

        val unknownUser = assertIs<AuthResult.Failure>(
            login("unknown@gymloop.de", "SuperSecret123")
        )
        assertEquals(AuthError.InvalidCredentials, unknownUser.error)
    }

    @Test
    fun getCurrentUserReturnsProfileOrUnauthorized() = runTest {
        val repo = FakeUserRepository()
        val register = RegisterUserUseCase(repo, FakePasswordHasher(), FakeTokenProvider(), FakeUserIdGenerator())
        val getCurrentUser = GetCurrentUserUseCase(repo)

        register("athlete@gymloop.de", "SuperSecret123")

        val found = assertIs<AuthResult.Success<AuthenticatedUser>>(getCurrentUser(UserId("user-1")))
        assertEquals(Email.of("athlete@gymloop.de"), found.value.email)

        val missing = assertIs<AuthResult.Failure>(getCurrentUser(UserId("missing-id")))
        assertEquals(AuthError.Unauthorized, missing.error)
    }

    private class FakeUserRepository : UserRepository {
        private val users = mutableMapOf<UserId, User>()

        override suspend fun findByEmail(email: Email): User? =
            users.values.firstOrNull { it.email == email }

        override suspend fun findById(id: UserId): User? = users[id]

        override suspend fun save(user: User): User {
            users[user.id] = user
            return user
        }
    }

    private class FakePasswordHasher : PasswordHasher {
        override fun hash(password: RawPassword): PasswordHash = PasswordHash("hashed:${password.value}")
        override fun verify(password: RawPassword, hash: PasswordHash): Boolean =
            hash.value == "hashed:${password.value}"
    }

    private class FakeTokenProvider : TokenProvider {
        override fun generateToken(user: User): AuthToken = AuthToken("token-for-${user.id.value}")
    }

    private class FakeUserIdGenerator : UserIdGenerator {
        private var counter = 0
        override fun nextId(): UserId = UserId("user-${++counter}")
    }
}
