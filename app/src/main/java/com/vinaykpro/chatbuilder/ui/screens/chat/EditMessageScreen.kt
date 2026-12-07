package com.vinaykpro.chatbuilder.ui.screens.chat

import android.app.Application
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.vinaykpro.chatbuilder.R
import com.vinaykpro.chatbuilder.data.local.BodyStyle
import com.vinaykpro.chatbuilder.data.local.FileEntity
import com.vinaykpro.chatbuilder.data.local.MessageEntity
import com.vinaykpro.chatbuilder.ui.components.BasicToolbar
import com.vinaykpro.chatbuilder.ui.components.ElevatedCard
import com.vinaykpro.chatbuilder.ui.components.Message
import com.vinaykpro.chatbuilder.ui.components.SenderMessage
import com.vinaykpro.chatbuilder.ui.theme.LightColorScheme
import com.vinaykpro.chatbuilder.ui.theme.LocalThemeEntity
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.EditMessageScreen(
    chatId: Int,
    messageId: Int,
    navController: NavController,
    isPremium: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val model: ChatViewModel = viewModel(
        factory = ChatViewModelFactory(context.applicationContext as Application, chatId)
    )

    val prefs = context.getSharedPreferences("my_prefs", android.content.Context.MODE_PRIVATE)
    val userEmail = prefs.getString("google_user_email", null)
    val isOwner = (userEmail == "akcreations470@gmail.com")
    val effectivePremium = isPremium || isOwner

    val theme = LocalThemeEntity.current
    val chatDetails by model.chatDetails.collectAsState()

    val bodyStyle = remember(theme.bodystyle) {
        try {
            Json.decodeFromString<BodyStyle>(theme.bodystyle)
        } catch (_: Exception) {
            BodyStyle()
        }
    }

    val themeBodyColors = remember(bodyStyle) {
        bodyStyle.toParsed(false)
    }

    var originalMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var messageText by remember { mutableStateOf("") }
    var attachedFileEntity by remember { mutableStateOf<FileEntity?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(messageId) {
        val msg = model.getMessageById(messageId)
        if (msg != null) {
            originalMessage = msg
            messageText = msg.message ?: ""
            if (msg.fileId != null) {
                attachedFileEntity = model.getFileById(msg.fileId)
            }
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedFile = model.saveMediaFile(context, uri)
                if (savedFile != null) {
                    attachedFileEntity = savedFile
                    Toast.makeText(context, "Media attached", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to attach media", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val isSender = remember(originalMessage, chatDetails) {
        val senderId = chatDetails?.senderId ?: -1
        originalMessage?.userid == senderId
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                bottom = WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding()
            )
    ) {
        BasicToolbar(
            name = "Edit Message",
            onBackClick = { navController.popBackStack() }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Preview Section
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "LIVE PREVIEW",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LightColorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(themeBodyColors.chatBackground)
                        .padding(vertical = 10.dp)
                ) {
                    if (isSender) {
                        SenderMessage(
                            text = messageText,
                            sentTime = originalMessage?.time ?: "12:00 PM",
                            file = attachedFileEntity,
                            color = themeBodyColors.senderBubble,
                            textColor = themeBodyColors.textPrimary,
                            textColorSecondary = themeBodyColors.textSecondary,
                            showTicks = false,
                            isFirst = true,
                            isStarred = originalMessage?.isStarred == true
                        )
                    } else {
                        Message(
                            text = messageText,
                            sentTime = originalMessage?.time ?: "12:00 PM",
                            senderName = originalMessage?.username ?: "User",
                            file = attachedFileEntity,
                            color = themeBodyColors.receiverBubble,
                            textColor = themeBodyColors.textPrimary,
                            textColorSecondary = themeBodyColors.textSecondary,
                            isFirst = true,
                            isStarred = originalMessage?.isStarred == true
                        )
                    }
                }
            }

            // Message Text Input Card
            ElevatedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Message Text",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            unfocusedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Enter message text...") }
                    )
                }
            }

            // Media Attachment Controls Card
            ElevatedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "Media Attachment",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            painter = painterResource(R.drawable.ic_go_pro_crown),
                            contentDescription = "Pro feature",
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    val handleMediaAction = { action: () -> Unit ->
                        if (effectivePremium) {
                            action()
                        } else {
                            navController.navigate("premium")
                        }
                    }

                    if (attachedFileEntity != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_file),
                                contentDescription = "Attached File",
                                tint = LightColorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attachedFileEntity?.displayname ?: "Attached File",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = attachedFileEntity?.size ?: "",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { handleMediaAction { mediaPickerLauncher.launch("*/*") } },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    "Replace Media",
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }

                            OutlinedButton(
                                onClick = { handleMediaAction { attachedFileEntity = null } },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Remove")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { handleMediaAction { mediaPickerLauncher.launch("*/*") } },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_camera),
                                contentDescription = "Add Media",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Add Photo / Media",
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Save Changes Button
            Button(
                onClick = {
                    if (messageText.trim().isEmpty() && attachedFileEntity == null) {
                        Toast.makeText(
                            context,
                            "Message content cannot be completely empty",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@Button
                    }

                    isSaving = true
                    val newFileId = attachedFileEntity?.fileid
                    val originalFileId = originalMessage?.fileId

                    model.updateMessageWithMedia(
                        context = context,
                        messageId = messageId,
                        newText = messageText.trim(),
                        newFileId = newFileId,
                        oldFileId = originalFileId
                    )

                    Toast.makeText(context, "Message saved successfully", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LightColorScheme.primary
                )
            ) {
                Text(
                    text = "Save Changes",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
