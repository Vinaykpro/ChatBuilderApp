package com.vinaykpro.chatbuilder.ui.screens.starredmessages

import android.app.Application
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.vinaykpro.chatbuilder.R
import com.vinaykpro.chatbuilder.data.local.AppDatabase
import com.vinaykpro.chatbuilder.data.local.BodyStyle
import com.vinaykpro.chatbuilder.data.local.MessageEntity
import com.vinaykpro.chatbuilder.data.utils.DebounceClickHandler
import com.vinaykpro.chatbuilder.ui.components.BasicToolbar
import com.vinaykpro.chatbuilder.ui.components.Message
import com.vinaykpro.chatbuilder.ui.screens.chat.toParsed
import com.vinaykpro.chatbuilder.ui.theme.LocalThemeEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json

class StarredMessagesViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).messageDao()
    private val chatDao = AppDatabase.getInstance(application).chatDao()

    val starredMessages: StateFlow<List<MessageEntity>> = dao.getAllStarredMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatsMap: StateFlow<Map<Int, String>> = chatDao.getAllChats()
        .map { list -> list.associate { it.chatid to it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.StarredMessagesScreen(
    navController: NavController = rememberNavController(),
    isDarkTheme: Boolean = false,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val model: StarredMessagesViewModel = viewModel()
    val messages by model.starredMessages.collectAsState(emptyList())
    val chatsMap by model.chatsMap.collectAsState(emptyMap())

    val theme = LocalThemeEntity.current
    val bodyStyle = remember(theme.bodystyle) {
        try {
            Json.decodeFromString<BodyStyle>(theme.bodystyle)
        } catch (_: Exception) {
            BodyStyle()
        }
    }
    val themeBodyColors = remember(bodyStyle, isDarkTheme) {
        bodyStyle.toParsed(isDarkTheme)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeBodyColors.chatBackground)
            .padding(
                bottom = WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding()
            )
    ) {
        BasicToolbar("Starred messages", onBackClick = {
            navController.popBackStack()
        })
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 30.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Starred messages will appear here. Long-press any message in a chat and tap the star icon to save it.",
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(messages, key = { msg -> msg.messageId }) { msg ->
                    val chatName = chatsMap[msg.chatid] ?: "Chat ${msg.chatid}"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Top Header: Chat Name + Date/Time + Right Arrow
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painterResource(R.drawable.user),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(35.dp)
                                        .padding(horizontal = 4.dp)
                                )
                                Text(
                                    text = chatName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeBodyColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Text(
                                    text = (msg.date ?: "").trim(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = themeBodyColors.textSecondary,
                                    modifier = Modifier.padding(end = 6.dp)
                                )

                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow),
                                    contentDescription = "Go to chat",
                                    tint = themeBodyColors.textSecondary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(-90f)
                                )
                            }

                            // Body: Message bubble
                            val displayText = remember(msg) {
                                if (msg.fileId != null) {
                                    val rawText = msg.message ?: ""
                                    val isGenericText = rawText.isBlank() ||
                                            rawText.lowercase().contains("file attached") ||
                                            rawText.lowercase().contains("media omitted") ||
                                            rawText.lowercase().contains("mídia omitida") ||
                                            rawText.lowercase().contains("arquivo anexado")
                                    if (!isGenericText) {
                                        "$rawText\n📷 [Media attached • Tap to view in chat]"
                                    } else {
                                        "📷 Media file • Tap to view in chat"
                                    }
                                } else {
                                    msg.message ?: ""
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp)
                            ) {
                                Message(
                                    text = displayText,
                                    sentTime = msg.time ?: "",
                                    senderName = msg.username ?: "User",
                                    isFirst = true,
                                    isStarred = true,
                                    senderColor = themeBodyColors.textPrimary,
                                    textColor = themeBodyColors.textPrimary,
                                    textColorSecondary = themeBodyColors.textSecondary,
                                    color = themeBodyColors.receiverBubble,
                                    animatedVisibilityScope = animatedVisibilityScope
                                )
                            }

                            // Bottom Line Divider
                            HorizontalDivider(
                                modifier = Modifier.padding(top = 10.dp),
                                color = themeBodyColors.textSecondary.copy(alpha = 0.25f),
                                thickness = 0.8.dp
                            )
                        }

                        // Transparent Click Overlay
                        Spacer(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable {
                                    DebounceClickHandler.run {
                                        navController.navigate("chat/${msg.chatid}?messageId=${msg.messageId}")
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}
