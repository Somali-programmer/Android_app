package com.example.data.repository

import com.example.data.local.SessionManager
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import com.example.data.security.PasswordHasher
import com.example.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class AuthError(message: String) : Exception(message) {
    data object EmailAlreadyExists : AuthError("EMAIL_EXISTS")
    data object InvalidCredentials : AuthError("INVALID_CREDENTIALS")
    data object InvalidInput : AuthError("INVALID_INPUT")
}

interface AuthRepository {
    val currentUser: Flow<UserProfile?>
    suspend fun signUp(fullName: String, email: String, password: String): Result<UserProfile>
    suspend fun signIn(email: String, password: String): Result<UserProfile>
    suspend fun signOut()
    suspend fun updateProfile(userId: String, fullName: String, bio: String): Result<Unit>
}

class LocalAuthRepository(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) : AuthRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val currentUser: Flow<UserProfile?> = sessionManager.activeUserId.flatMapLatest { userId ->
        if (userId.isNullOrBlank()) {
            flowOf(null)
        } else {
            userDao.observeById(userId).map { entity -> entity?.toProfile() }
        }
    }

    override suspend fun signUp(
        fullName: String,
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedName = fullName.trim()
            val normalizedEmail = email.trim().lowercase()
            if (trimmedName.isBlank() || normalizedEmail.isBlank() || password.length < 6) {
                throw AuthError.InvalidInput
            }
            if (userDao.findByEmail(normalizedEmail) != null) {
                throw AuthError.EmailAlreadyExists
            }
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hash(password, salt)
            val entity = UserEntity(
                id = UUID.randomUUID().toString(),
                fullName = trimmedName,
                email = normalizedEmail,
                passwordHash = hash,
                passwordSalt = salt,
                bio = "",
                createdAt = System.currentTimeMillis()
            )
            userDao.insert(entity)
            sessionManager.setActiveUserId(entity.id)
            entity.toProfile()
        }
    }

    override suspend fun signIn(
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedEmail = email.trim().lowercase()
            val existing = userDao.findByEmail(normalizedEmail)
                ?: throw AuthError.InvalidCredentials
            if (!PasswordHasher.verify(password, existing.passwordSalt, existing.passwordHash)) {
                throw AuthError.InvalidCredentials
            }
            sessionManager.setActiveUserId(existing.id)
            existing.toProfile()
        }
    }

    override suspend fun signOut() {
        withContext(Dispatchers.IO) {
            sessionManager.clearSession()
        }
    }

    override suspend fun updateProfile(
        userId: String,
        fullName: String,
        bio: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedName = fullName.trim()
            if (trimmedName.isBlank()) throw AuthError.InvalidInput
            userDao.updateProfile(userId, trimmedName, bio.trim())
        }
    }

    private fun UserEntity.toProfile() = UserProfile(
        id = id,
        fullName = fullName,
        email = email,
        bio = bio,
        createdAt = createdAt
    )
}
