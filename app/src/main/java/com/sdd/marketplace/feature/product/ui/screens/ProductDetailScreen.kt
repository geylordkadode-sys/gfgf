package com.sdd.marketplace.feature.product.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.sdd.marketplace.core.navigation.Screen
import com.sdd.marketplace.core.ui.components.*
import com.sdd.marketplace.core.ui.theme.*
import com.sdd.marketplace.domain.model.Product
import com.sdd.marketplace.domain.model.Review
import com.sdd.marketplace.domain.model.User
import com.sdd.marketplace.feature.product.viewmodel.ProductDetailEvent
import com.sdd.marketplace.feature.product.viewmodel.ProductViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProductDetailScreen(
    navController: NavController,
    viewModel: ProductViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ProductDetailEvent.NavigateToChat -> navController.navigate(Screen.ChatDetail.createRoute(event.chatId))
                else -> {}
            }
        }
    }

    if (uiState.isLoading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SddPink) }; return }
    uiState.product?.let { product ->
        Scaffold(
            bottomBar = {
                Surface(shadowElevation = 8.dp) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SddOutlineButton("Add to Cart", onClick = { }, modifier = Modifier.weight(1f))
                        SddButton("Buy Now", onClick = { }, modifier = Modifier.weight(1f))
                    }
                }
            }
        ) { padding ->
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                // Image Gallery
                item {
                    Box {
                        HorizontalPager(
                            state = rememberPagerState(pageCount = { product.images.size.coerceAtLeast(1) }),
                            modifier = Modifier.fillMaxWidth().height(300.dp)
                        ) { page ->
                            AsyncImage(
                                model = product.images.getOrNull(page),
                                contentDescription = product.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Row(Modifier.fillMaxWidth().align(Alignment.TopStart).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.Filled.ArrowBack, "Back", tint = Color.White, modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape).padding(4.dp))
                            }
                            Row {
                                IconButton(onClick = { }) { Icon(Icons.Filled.Share, "Share", tint = Color.White) }
                                IconButton(onClick = { }) { Icon(Icons.Outlined.ShoppingCart, "Cart", tint = Color.White) }
                                IconButton(onClick = { }) { Icon(Icons.Filled.MoreVert, "More", tint = Color.White) }
                            }
                        }
                        IconButton(
                            onClick = { viewModel.toggleFavorite() },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        ) {
                            Icon(
                                if (uiState.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                "Favorite", tint = if (uiState.isFavorite) SddPink else Color.White
                            )
                        }
                        Text(
                            "${(uiState.selectedImageIndex + 1)}/${product.images.size.coerceAtLeast(1)}",
                            color = Color.White, fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Product Info
                item {
                    Column(Modifier.padding(16.dp)) {
                        if (product.isFeatured) {
                            Surface(color = SddPink.copy(alpha = 0.15f), shape = RoundedCornerShape(20.dp)) {
                                Text("Best Seller", color = SddPink, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(product.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("₹${String.format("%.0f", product.price)}", color = SddPink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            product.discountPrice?.let { original ->
                                Spacer(Modifier.width(8.dp))
                                Text("₹${String.format("%.0f", original)}", fontSize = 14.sp, color = Color.Gray, style = androidx.compose.ui.text.TextStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
                                Spacer(Modifier.width(4.dp))
                                val discount = ((original - product.price) / original * 100).toInt()
                                Text("$discount% OFF", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StarRating(product.rating)
                            Spacer(Modifier.width(4.dp))
                            Text("${product.rating} (${product.reviewCount} Reviews)", fontSize = 12.sp)
                            Spacer(Modifier.width(12.dp))
                            Text("• ${product.viewCount}+ Sold", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Features Row
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FeaturePill(Icons.Outlined.Shield, "Premium\nQuality")
                        FeaturePill(Icons.Outlined.Refresh, "7 Days\nReturn")
                        FeaturePill(Icons.Outlined.LocalShipping, "Free\nDelivery")
                        FeaturePill(Icons.Outlined.Lock, "Secure\nPayment")
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Color Selection
                item {
                    Column(Modifier.padding(16.dp)) {
                        Text("Color: ${uiState.selectedColor ?: "Pink"}", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(Color(0xFFFFB6C1), Color(0xFFF5F5DC), Color(0xFF1C1C1C), Color(0xFF708090)).forEachIndexed { i, color ->
                                val colorName = listOf("Pink", "Beige", "Black", "Gray")[i]
                                Box(
                                    modifier = Modifier.size(32.dp).clip(CircleShape)
                                        .background(color)
                                        .border(if (uiState.selectedColor == colorName || (uiState.selectedColor == null && i == 0)) 2.dp else 0.dp, SddPink, CircleShape)
                                        .clickable { viewModel.selectColor(colorName) }
                                )
                            }
                        }
                    }
                }

                // Product Details
                item {
                    Column(Modifier.padding(16.dp)) {
                        Text("Product Details", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(product.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Seller Info
                uiState.seller?.let { seller ->
                    item { SellerInfoCard(seller, uiState.isFollowingSeller, onFollow = { viewModel.followSeller() }, onMessage = { viewModel.messageSeller() }, navController) }
                }

                // Reviews
                item {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Ratings & Reviews", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("See All", color = SddPink)
                        }
                        Spacer(Modifier.height(12.dp))
                        uiState.reviewSummary?.let { summary ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${String.format("%.1f", summary.averageRating)}", fontSize = 32.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Filled.Star, "Star", tint = StarYellow, modifier = Modifier.size(24.dp))
                            }
                            Text("(${summary.totalReviews} Reviews)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            (5 downTo 1).forEach { star ->
                                val count = summary.ratingBreakdown[star] ?: 0
                                val fraction = if (summary.totalReviews > 0) count.toFloat() / summary.totalReviews else 0f
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text("$star", fontSize = 12.sp, modifier = Modifier.width(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = SddPink, trackColor = SddPink.copy(alpha = 0.2f)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("$count", fontSize = 12.sp, modifier = Modifier.width(24.dp))
                                }
                            }
                        }
                    }
                }

                // Review List
                items(uiState.reviews.take(3)) { review ->
                    ReviewItem(review, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }

                item {
                    SddOutlineButton("Write a Review", onClick = { }, modifier = Modifier.padding(16.dp))
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ErrorMessage(uiState.error ?: "Product not found") { navController.popBackStack() }
    }
}

@Composable
fun FeaturePill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, label, tint = SddPink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SellerInfoCard(seller: User, isFollowing: Boolean, onFollow: () -> Unit, onMessage: () -> Unit, navController: NavController) {
    Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("Seller Information", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = seller.avatarUrl, contentDescription = seller.fullName,
                    modifier = Modifier.size(56.dp).clip(CircleShape), contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(seller.fullName, fontWeight = FontWeight.Bold)
                        if (seller.isVerified) { Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                    }
                    Text("Verified Seller", color = SddPink, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onFollow, shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SddPink)
                ) { Text(if (isFollowing) "Following" else "Follow", color = SddPink) }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SellerStat("${seller.rating}", "Rating")
                SellerStat("${seller.followerCount}", "Followers")
                SellerStat("${seller.productCount}", "Products")
                SellerStat("${seller.responseRate}%", "Response Rate")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { navController.navigate(Screen.Profile.createRoute(seller.id)) },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SddPink)
            ) {
                Icon(Icons.Outlined.Store, "Shop", tint = SddPink)
                Spacer(Modifier.width(4.dp))
                Text("View Seller Shop", color = SddPink)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Filled.ChevronRight, "", tint = SddPink)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onMessage) { Icon(Icons.Outlined.Message, "Message", tint = SddPink); Spacer(Modifier.width(4.dp)); Text("Message", color = SddPink) }
                TextButton(onClick = onFollow) { Icon(Icons.Outlined.PersonAdd, "Follow", tint = SddPink); Spacer(Modifier.width(4.dp)); Text(if (isFollowing) "Following" else "Follow", color = SddPink) }
                TextButton(onClick = {}) { Icon(Icons.Outlined.Share, "Share", tint = SddPink); Spacer(Modifier.width(4.dp)); Text("Share", color = SddPink) }
            }
        }
    }
}

@Composable
fun SellerStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ReviewItem(review: Review, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = review.reviewer?.avatarUrl, contentDescription = review.reviewer?.fullName,
                modifier = Modifier.size(36.dp).clip(CircleShape), contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(review.reviewer?.fullName ?: "User", fontWeight = FontWeight.Medium)
                if (review.isVerifiedPurchase) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Verified, "Verified", tint = SuccessGreen, modifier = Modifier.size(12.dp))
                    Text(" Verified Purchase", fontSize = 11.sp, color = SuccessGreen)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        StarRating(review.rating.toDouble(), size = 14.dp)
        Spacer(Modifier.height(4.dp))
        Text(review.comment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Divider(Modifier.padding(top = 12.dp))
    }
}
