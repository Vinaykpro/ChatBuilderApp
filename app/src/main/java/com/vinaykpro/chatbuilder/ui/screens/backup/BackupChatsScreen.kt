package com.vinaykpro.chatbuilder.ui.screens.backup

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.vinaykpro.chatbuilder.R
import com.vinaykpro.chatbuilder.ui.components.BasicToolbar
import com.vinaykpro.chatbuilder.ui.components.ElevatedCard
import com.vinaykpro.chatbuilder.ui.navigation.Routes
import com.vinaykpro.chatbuilder.ui.theme.LightColorScheme

@Composable
fun BackupChatsScreen(
    navController: NavController = rememberNavController(),
    isPremium: Boolean = false
) {
    val context = LocalContext.current
    val model: BackupChatsViewModel = viewModel()

    val isOwner = (model.userEmail == OWNER_EMAIL)
    val effectivePremium = isPremium || isOwner

    var showBackupConfirmDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(Exception::class.java)
                if (account != null) {
                    model.onSignInSuccess(account)
                    Toast.makeText(context, "Signed in as ${account.email}", Toast.LENGTH_SHORT)
                        .show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Google Sign-In failed: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        model.checkExistingSignIn(context)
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
        BasicToolbar("Backup Chats", onBackClick = {
            navController.popBackStack()
        })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Privacy & Security Banner Card
            ElevatedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(LightColorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_lockedchats),
                            contentDescription = "Security",
                            tint = LightColorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "100% Private & Secure",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Your backup is encrypted and stored exclusively in your personal Google Drive account. ChatBuilder collects zero data from your backup.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Google Account Status & Action Card
            ElevatedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Google Account",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (model.userEmail == null) {
                        // Unauthenticated State: Sign In Button
                        Text(
                            text = "Connect your Google Account to enable automatic and manual backups to your Drive.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                val signInIntent = model.getGoogleSignInClient(context).signInIntent
                                googleSignInLauncher.launch(signInIntent)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LightColorScheme.primary
                            )
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.user),
                                contentDescription = "Google",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign in with Google",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        // Authenticated State: Email, Backup/Restore controls, Sign Out
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(LightColorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_google),
                                    contentDescription = "Google account",
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = model.userEmail ?: "",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (isPremium)
                                        Text(
                                            text = "\uD83D\uDC51",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = LightColorScheme.primary
                                        )
                                    if (isOwner) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "[owner]",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = LightColorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = "Last Backup: ${model.lastBackupTime ?: "Never"}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Backup Now Button
                        Button(
                            onClick = { showBackupConfirmDialog = true },
                            enabled = !model.isBackingUp && !model.isRestoring,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LightColorScheme.primary
                            )
                        ) {
                            if (model.isBackingUp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "Backing up to Drive...",
                                    fontSize = 15.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_export),
                                    contentDescription = "Backup",
                                    tint = if (effectivePremium) Color(0xFFFFD700) else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (effectivePremium) "Backup Now" else "Backup Now \uD83D\uDC51 or [Ad]",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Restore Now Button
                        OutlinedButton(
                            onClick = { showRestoreDialog = true },
                            enabled = !model.isBackingUp && !model.isRestoring,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                brush = androidx.compose.ui.graphics.SolidColor(if (MaterialTheme.colorScheme == LightColorScheme) LightColorScheme.primary else Color.White)
                            )
                        ) {
                            if (model.isRestoring) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = if (MaterialTheme.colorScheme == LightColorScheme) LightColorScheme.primary else Color.White,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "Restoring from Drive...",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (MaterialTheme.colorScheme == LightColorScheme) LightColorScheme.primary else Color.White
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_import),
                                    contentDescription = "Restore",
                                    tint = if (MaterialTheme.colorScheme == LightColorScheme) LightColorScheme.primary else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Restore Now",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (MaterialTheme.colorScheme == LightColorScheme) LightColorScheme.primary else Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Manage Backups Button (Disabled / Coming soon)
                        OutlinedButton(
                            onClick = { },
                            enabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_stats),
                                contentDescription = "Manage",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Manage Backups [next update]",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.alpha(0.5f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Sign Out Link
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { model.signOut(context) }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sign out of Google Account",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Backup & Restore Information Card
            ElevatedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(LightColorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_starredmessages),
                                contentDescription = "Dedications",
                                tint = LightColorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = "Why Backup Was Built",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Text(
                        text = "A user named Vanshika lost all her chats and memories when she accidentally deleted the app. To make sure no user ever loses their precious chat history again, this feature was built!",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "How Backing Up Works",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        text = "1. Sign in with your Google Account above.\n" +
                                "2. Tap 'Backup Now'. ChatBuilder creates a secure backup for each of your chats.\n" +
                                "3. Includes messages, profile pictures, and media files (photos, videos, documents).\n" +
                                "4. Backups are uploaded to your personal Google Drive appData folder (100% private and invisible to others).\n" +
                                "5. For now whenever you click backup all local chats and media will be backed up fresh meaning older backups will be gone, I will implement manage backups in the next update to let users view and manage individual chat backups more efficiently.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "How Restoring Works",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        text = "1. Tap 'Restore Now' on any device signed into the same Google Account.\n" +
                                "2. ChatBuilder finds all chat backups stored on your Google Drive.\n" +
                                "3. Downloads and imports your chats, profile pictures, and media seamlessly.\n" +
                                "4. Restoring chats will import all chats from the backup so if u restore twice you will get duplicate chats downloaded but for optimization media will not be saved twice so be careful when deleting media in one chat could erase them in all instances of that chat.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(
                Modifier
                    .height(10.dp)
            )
        }
    }

    if (showBackupConfirmDialog) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x59000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { showBackupConfirmDialog = false }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(
                        color = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(25.dp)
                    )
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Back Up Chats to Google Drive?",
                    fontSize = 20.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight(500),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "This action will replace your previous Google Drive backup with a fresh backup of all your current local chats and media.",
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Row {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Cancel",
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight(500),
                        color = LightColorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = 15.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showBackupConfirmDialog = false }
                            .padding(vertical = 6.dp, horizontal = 12.dp)
                    )
                    Text(
                        text = "Back Up",
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight(500),
                        color = LightColorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showBackupConfirmDialog = false
                                model.backupAllChatsToDrive(context, isPremium)
                            }
                            .padding(vertical = 6.dp, horizontal = 12.dp)
                    )
                }
            }
        }
    }

    if (showRestoreDialog) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x59000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { showRestoreDialog = false }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(
                        color = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(25.dp)
                    )
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Restore Chats from Google Drive?",
                    fontSize = 20.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight(500),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "This will import all chat backups from your Google Drive account, including chats that may already be present on your device.",
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Row {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Cancel",
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight(500),
                        color = LightColorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = 15.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showRestoreDialog = false }
                            .padding(vertical = 6.dp, horizontal = 12.dp)
                    )
                    Text(
                        text = "Restore",
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight(500),
                        color = LightColorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showRestoreDialog = false
                                model.restoreAllChatsFromDrive(context)
                            }
                            .padding(vertical = 6.dp, horizontal = 12.dp)
                    )
                }
            }
        }
    }

    if (model.isBackingUp || model.isRestoring) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x59000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(
                        color = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(25.dp)
                    )
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (model.isBackingUp) "Backing Up Chats..." else "Restoring Chats...",
                    fontSize = 20.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight(500),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = model.currentProgressText,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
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
        }
    }
}
