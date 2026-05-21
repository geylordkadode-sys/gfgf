package com.sdd.marketplace.domain.repository

import com.sdd.marketplace.domain.model.Review
import com.sdd.marketplace.domain.model.ReviewSummary
import kotlinx.coroutines.flow.Flow

interface ReviewRepository {
    fun getProductReviews(productId: String): Flow<List<Review>>
    fun getSellerReviews(sellerId: String): Flow<List<Review>>
    suspend fun getReviewSummary(productId: String): ReviewSummary
    suspend fun writeReview(productId: String, sellerId: String, rating: Int, comment: String): Result<Review>
    suspend fun markHelpful(reviewId: String): Result<Unit>
}
