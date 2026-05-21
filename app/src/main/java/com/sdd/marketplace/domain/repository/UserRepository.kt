package com.sdd.marketplace.domain.repository

import com.sdd.marketplace.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun getUserProfile(userId: String): Flow<User?>
    suspend fun updateProfile(user: User): Result<User>
    suspend fun updateAvatar(imagePath: String): Result<String>
    suspend fun followUser(userId: String): Result<Unit>
    suspend fun unfollowUser(userId: String): Result<Unit>
    fun isFollowing(userId: String): Flow<Boolean>
    fun getFollowers(userId: String): Flow<List<User>>
    fun getFollowing(userId: String): Flow<List<User>>
    suspend fun requestVerification(): Result<Unit>
    suspend fun updateOnlineStatus(isOnline: Boolean)
}
