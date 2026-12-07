package com.vinaykpro.chatbuilder.ui.screens.backup

import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.vinaykpro.chatbuilder.R
import com.vinaykpro.chatbuilder.ui.components.BasicToolbar
import com.vinaykpro.chatbuilder.ui.screens.theme.rememberCustomProfileIconPainter
import com.vinaykpro.chatbuilder.ui.theme.LightColorScheme

@Composable
fun ManageBackupsScreen(
    navController: NavController
) {
    val context = LocalContext.current
    val model: BackupChatsViewModel = viewModel()

    val localChats by model.localChats.collectAsState(emptyList())
    val backedUpChatIds by model.backedUpChatIds.collectAsState(emptySet())
    val remoteBackupFiles by model.remoteBackupFiles.collectAsState(emptyMap())

    var selectedChatToRestore by remember { mutableStateOf<DriveBackupFileInfo?>(null) }

    LaunchedEffect(Unit) {
        model.loadRemoteBackups(context)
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
        BasicToolbar("Manage Backups", onBackClick = {
            navController.popBackStack()
        })

        if (model.isFetchingBackups) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(30.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = LightColorScheme.primary)
                    Text(
                        text = "Fetching backups from Google Drive...",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (localChats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(30.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No local chats found to back up.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Your Chats & Backup Status",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                items(localChats, key = { chat -> chat.chatid }) { chat ->
                    val isBackedUp = backedUpChatIds.contains(chat.chatid)
                    val profilePainter = rememberCustomProfileIconPainter(
                        chatId = chat.chatid,
                        refreshKey = 0,
                        fallback = R.drawable.user
                    )

                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = profilePainter,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chat.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isBackedUp) "Status: Backed Up to Drive" else "Status: Not Backed Up",
                                    fontSize = 12.sp,
                                    color = if (isBackedUp) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (isBackedUp) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFE8F5E9))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Backed Up",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        model.backupSingleChatToDrive(context, chat)
                                    },
                                    enabled = !model.isBackingUp && !model.isRestoring
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_export),
                                        contentDescription = "Backup Chat",
                                        tint = LightColorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Remote-only backups section
                val remoteOnlyEntries = remoteBackupFiles.values.filter { remote ->
                    localChats.none { it.chatid == remote.chatId }
                }

                if (remoteOnlyEntries.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Cloud-Only Backups (Not on this device)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    items(remoteOnlyEntries, key = { file -> file.fileId }) { remoteFile ->
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(LightColorScheme.primary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.user),
                                        contentDescription = null,
                                        tint = LightColorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = remoteFile.chatName,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${remoteFile.messageCount} messages • ${(remoteFile.fileSize / 1024)} KB",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }

                                OutlinedButton(
                                    onClick = { selectedChatToRestore = remoteFile },
                                    enabled = !model.isBackingUp && !model.isRestoring,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedChatToRestore != null) {
        AlertDialog(
            onDismissRequest = { selectedChatToRestore = null },
            title = { Text("Restore Chat?", fontWeight = FontWeight.Bold) },
            text = { Text("Restore '${selectedChatToRestore?.chatName}' as a new chat on this device?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val fileInfo = selectedChatToRestore!!
                        selectedChatToRestore = null
                        model.restoreSingleChatFromDrive(context, fileInfo.fileId)
                    }
                ) {
                    Text("Restore", fontWeight = FontWeight.Bold, color = LightColorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedChatToRestore = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (model.isBackingUp || model.isRestoring) {
        AlertDialog(
            onDismissRequest = { },
            title = {
                Text(
                    text = if (model.isBackingUp) "Backing Up Chat..." else "Restoring Chat...",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = model.currentProgressText,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    LinearProgressIndicator(
                        progress = { model.currentProgressFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = LightColorScheme.primary,
                        trackColor = LightColorScheme.primary.copy(alpha = 0.2f)
                    )
                }
            },
            confirmButton = {}
        )
    }
}
