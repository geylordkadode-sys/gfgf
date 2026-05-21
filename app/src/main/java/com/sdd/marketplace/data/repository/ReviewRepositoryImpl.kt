package com.sdd.marketplace.data.repository

import com.sdd.marketplace.data.mappers.toDomain
import com.sdd.marketplace.data.remote.dto.ReviewDto
import com.sdd.marketplace.domain.model.Review
import com.sdd.marketplace.domain.model.ReviewSummary
import com.sdd.marketplace.domain.repository.AuthRepository
import com.sdd.marketplace.domain.repository.ReviewRepository
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReviewRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val authRepository: AuthRepository
) : ReviewRepository {

    override fun getProductReviews(productId: String): Flow<List<Review>> = flow {
        val dtos = postgrest["reviews"].select {
            filter { eq("product_id", productId) }
            order("created_at", ascending = false)
        }.decodeList<ReviewDto>()
        emit(dtos.map { it.toDomain() })
    }

    override fun getSellerReviews(sellerId: String): Flow<List<Review>> = flow {
        val dtos = postgrest["reviews"].select {
            filter { eq("seller_id", sellerId) }
            order("created_at", ascending = false)
        }.decodeList<ReviewDto>()
        emit(dtos.map { it.toDomain() })
    }

    override suspend fun getReviewSummary(productId: String): ReviewSummary {
        return try {
            val reviews = postgrest["reviews"].select {
                filter { eq("product_id", productId) }
            }.decodeList<ReviewDto>()
            val avg = if (reviews.isEmpty()) 0.0 else reviews.sumOf { it.rating }.toDouble() / reviews.size
            val breakdown = (1..5).associateWith { rating -> reviews.count { it.rating == rating } }
            ReviewSummary(averageRating = avg, totalReviews = reviews.size, ratingBreakdown = breakdown)
        } catch (e: Exception) {
            ReviewSummary(0.0, 0, emptyMap())
        }
    }

    override suspend fun writeReview(productId: String, sellerId: String, rating: Int, comment: String): Result<Review> = runCatching {
        val userId = authRepository.getCurrentUserId() ?: throw Exception("Not authenticated")
        postgrest["reviews"].insert(mapOf(
            "product_id" to productId,
            "reviewer_id" to userId,
            "seller_id" to sellerId,
            "rating" to rating,
            "comment" to comment,
            "is_verified_purchase" to false
        )) { select() }.decodeSingle<ReviewDto>().toDomain()
    }

    override suspend fun markHelpful(reviewId: String): Result<Unit> = runCatching {
        postgrest.rpc("increment_review_helpful", mapOf("review_id" to reviewId))
    }
}
