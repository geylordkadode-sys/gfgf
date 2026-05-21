package com.sdd.marketplace.feature.chat.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.sdd.marketplace.core.ui.components.VerifiedBadge
import com.sdd.marketplace.core.ui.theme.SddPink
import com.sdd.marketplace.domain.model.Message
import com.sdd.marketplace.domain.model.MessageType
import com.sdd.marketplace.feature.chat.viewmodel.ChatDetailViewModel

@Composable
fun ChatDetailScreen(
    navController: NavController,
    viewModel: ChatDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) listState.animateScrollToItem(uiState.messages.size - 1)
    }

    val otherUser = uiState.chat?.participants?.firstOrNull { it.id != uiState.currentUserId }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Filled.ArrowBack, "Back") }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = otherUser?.avatarUrl, contentDescription = otherUser?.fullName,
                            modifier = Modifier.size(36.dp).clip(CircleShape), contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(otherUser?.fullName ?: "Chat", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                if (otherUser?.isVerified == true) { Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                            }
                            Text(
                                if (uiState.partnerTyping) "Typing..." else if (otherUser?.isOnline == true) "Online" else "Offline",
                                color = if (otherUser?.isOnline == true) com.sdd.marketplace.core.ui.theme.OnlineGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { }) { Icon(Icons.Filled.MoreVert, "More") }
                }
            )
        },
        bottomBar = {
            ChatInputBar(
                messageText = uiState.messageText,
                onMessageChanged = { viewModel.onMessageTextChanged(it) },
                onSend = { viewModel.sendMessage() },
                onAttach = { },
                onLocation = { viewModel.sendLocation(28.6139, 77.2090, "Connaught Place, New Delhi") }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Spacer(Modifier.height(8.dp)) }
            items(uiState.messages, key = { it.id }) { message ->
                val isMine = message.senderId == uiState.currentUserId
                MessageBubble(message = message, isMine = isMine)
            }
            if (uiState.partnerTyping) {
                item { TypingIndicator() }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
fun MessageBubble(message: Message, isMine: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            when (message.type) {
                MessageType.LOCATION -> LocationMessageBubble(message, isMine)
                MessageType.IMAGE -> ImageMessageBubble(message, isMine)
                else -> TextMessageBubble(message, isMine)
            }
        }
    }
}

@Composable
fun TextMessageBubble(message: Message, isMine: Boolean) {
    Box(
        modifier = Modifier.background(
            color = if (isMine) SddPink else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(
                topStart = 16.dp, topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            )
        ).padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column {
            Text(message.content, color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface)
            Row(modifier = Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                Text(message.sentAt.takeLast(5), fontSize = 10.sp, color = if (isMine) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant)
                if (isMine) {
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        if (message.isRead) Icons.Filled.DoneAll else Icons.Filled.Done,
                        "Read", tint = if (message.isRead) Color.Cyan else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ImageMessageBubble(message: Message, isMine: Boolean) {
    Box(
        modifier = Modifier.background(
            color = if (isMine) SddPink else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp)
        ).padding(4.dp)
    ) {
        AsyncImage(
            model = message.imageUrl, contentDescription = "Image",
            modifier = Modifier.size(200.dp).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun LocationMessageBubble(message: Message, isMine: Boolean) {
    val lat = message.latitude ?: 28.6139
    val lng = message.longitude ?: 77.2090
    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.width(240.dp)) {
        Column {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, "Location", tint = SddPink)
                Text("Location", fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text(message.sentAt.takeLast(5), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(
                modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(0.dp))
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = rememberCameraPositionState {
                        position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(LatLng(lat, lng), 14f)
                    },
                    uiSettings = MapUiSettings(zoomControlsEnabled = false, scrollGesturesEnabled = false, zoomGesturesEnabled = false)
                ) {
                    Marker(state = MarkerState(position = LatLng(lat, lng)))
                }
            }
            Column(Modifier.padding(8.dp)) {
                Text(message.locationAddress ?: "Location", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("Open in Maps", color = SddPink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun TypingIndicator() {
    Row(
        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { i ->
            val infiniteTransition = rememberInfiniteTransition(label = "typing$i")
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.3f, targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = androidx.compose.animation.core.tween(500, delayMillis = i * 150),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                ), label = "alpha$i"
            )
            Box(Modifier.size(6.dp).clip(CircleShape).background(SddPink.copy(alpha = alpha)))
        }
    }
}

@Composable
fun ChatInputBar(
    messageText: String, onMessageChanged: (String) -> Unit,
    onSend: () -> Unit, onAttach: () -> Unit, onLocation: () -> Unit
) {
    Surface(shadowElevation = 8.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onAttach) { Icon(Icons.Filled.Add, "Attach", tint = SddPink) }
            OutlinedTextField(
                value = messageText, onValueChange = onMessageChanged,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type a message...") },
                singleLine = true, maxLines = 3,
                shape = RoundedCornerShape(25.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SddPink)
            )
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = if (messageText.isBlank()) onLocation else onSend,
                modifier = Modifier.size(48.dp).clip(CircleShape).background(SddPink)
            ) {
                Icon(
                    if (messageText.isBlank()) Icons.Filled.Send else Icons.Filled.Send,
                    "Send", tint = Color.White
                )
            }
        }
    }
}
