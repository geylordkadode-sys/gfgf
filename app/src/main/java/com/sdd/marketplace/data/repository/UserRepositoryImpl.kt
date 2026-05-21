package com.sdd.marketplace.data.repository

import com.sdd.marketplace.data.local.dao.UserDao
import com.sdd.marketplace.data.local.entities.UserEntity
import com.sdd.marketplace.data.mappers.toDomain
import com.sdd.marketplace.data.remote.dto.UserDto
import com.sdd.marketplace.domain.model.User
import com.sdd.marketplace.domain.repository.AuthRepository
import com.sdd.marketplace.domain.repository.UserRepository
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.flow.*
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val storage: Storage,
    private val userDao: UserDao,
    private val authRepository: AuthRepository
) : UserRepository {

    override fun getUserProfile(userId: String): Flow<User?> = flow {
        try {
            val dto = postgrest["users"].select {
                filter { eq("id", userId) }
            }.decodeSingleOrNull<UserDto>()
            if (dto != null) {
                userDao.insertUser(dto.toEntity())
                emit(dto.toDomain())
            } else {
                emitAll(userDao.getUserById(userId).map { it?.toDomain() })
            }
        } catch (e: Exception) {
            Timber.e(e, "Error fetching user profile")
            emitAll(userDao.getUserById(userId).map { it?.toDomain() })
        }
    }

    override suspend fun updateProfile(user: User): Result<User> = runCatching {
        postgrest["users"].update(mapOf(
            "full_name" to user.fullName,
            "bio" to user.bio,
            "location" to user.location,
            "phone" to user.phone
        )) { filter { eq("id", user.id) }; select() }
            .decodeSingle<UserDto>().toDomain()
    }

    override suspend fun updateAvatar(imagePath: String): Result<String> = runCatching {
        val userId = authRepository.getCurrentUserId() ?: throw Exception("Not authenticated")
        val file = File(imagePath)
        val fileName = "avatars/$userId/avatar.jpg"
        storage.from("avatars").upload(fileName, file.readBytes(), upsert = true)
        val url = storage.from("avatars").publicUrl(fileName)
        postgrest["users"].update(mapOf("avatar_url" to url)) { filter { eq("id", userId) } }
        url
    }

    override suspend fun followUser(userId: String): Result<Unit> = runCatching {
        val currentUserId = authRepository.getCurrentUserId() ?: throw Exception("Not authenticated")
        postgrest["followers"].insert(mapOf("follower_id" to currentUserId, "following_id" to userId))
        postgrest.rpc("increment_follower_count", mapOf("user_id" to userId))
    }

    override suspend fun unfollowUser(userId: String): Result<Unit> = runCatching {
        val currentUserId = authRepository.getCurrentUserId() ?: throw Exception("Not authenticated")
        postgrest["followers"].delete {
            filter { eq("follower_id", currentUserId); eq("following_id", userId) }
        }
        postgrest.rpc("decrement_follower_count", mapOf("user_id" to userId))
    }

    override fun isFollowing(userId: String): Flow<Boolean> = flow {
        val currentUserId = authRepository.getCurrentUserId() ?: return@flow emit(false)
        try {
            val count = postgrest["followers"].select {
                filter { eq("follower_id", currentUserId); eq("following_id", userId) }
                count(io.github.jan.supabase.postgrest.query.Count.EXACT)
            }.countOrNull()
            emit((count ?: 0) > 0)
        } catch (e: Exception) {
            emit(false)
        }
    }

    override fun getFollowers(userId: String): Flow<List<User>> = flow {
        try {
            val dtos = postgrest["followers"].select {
                filter { eq("following_id", userId) }
            }.decodeList<UserDto>()
            emit(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override fun getFollowing(userId: String): Flow<List<User>> = flow {
        try {
            val dtos = postgrest["followers"].select {
                filter { eq("follower_id", userId) }
            }.decodeList<UserDto>()
            emit(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override suspend fun requestVerification(): Result<Unit> = runCatching {
        val userId = authRepository.getCurrentUserId() ?: throw Exception("Not authenticated")
        postgrest["verification_requests"].insert(mapOf(
            "user_id" to userId,
            "status" to "pending"
        ))
    }

    override suspend fun updateOnlineStatus(isOnline: Boolean) {
        try {
            val userId = authRepository.getCurrentUserId() ?: return
            postgrest["users"].update(mapOf(
                "is_online" to isOnline,
                "last_seen" to System.currentTimeMillis().toString()
            )) { filter { eq("id", userId) } }
        } catch (e: Exception) {
            Timber.e(e, "Error updating online status")
        }
    }

    private fun UserDto.toEntity() = UserEntity(
        id = id, fullName = fullName, email = email, phone = phone,
        avatarUrl = avatarUrl, bio = bio, isVerified = isVerified,
        isSeller = isSeller, rating = rating, reviewCount = reviewCount,
        followerCount = followerCount, followingCount = followingCount,
        productCount = productCount, soldCount = soldCount,
        responseRate = responseRate, location = location,
        joinedAt = joinedAt, isOnline = isOnline, lastSeen = lastSeen
    )

    private fun UserEntity.toDomain() = User(
        id = id, fullName = fullName, email = email, phone = phone,
        avatarUrl = avatarUrl, bio = bio, isVerified = isVerified,
        isSeller = isSeller, rating = rating, reviewCount = reviewCount,
        followerCount = followerCount, followingCount = followingCount,
        productCount = productCount, soldCount = soldCount,
        responseRate = responseRate, location = location,
        joinedAt = joinedAt, isOnline = isOnline, lastSeen = lastSeen
    )
}
