package com.vinaykpro.chatbuilder.ui.screens.backup

import android.app.Activity
import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.FileContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.vinaykpro.chatbuilder.data.local.AppDatabase
import com.vinaykpro.chatbuilder.data.local.ChatEntity
import com.vinaykpro.chatbuilder.data.local.FileEntity
import com.vinaykpro.chatbuilder.data.local.MessageEntity
import com.vinaykpro.chatbuilder.ui.screens.chat.ChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

const val OWNER_EMAIL = "akcreations470@gmail.com"

data class DriveBackupFileInfo(
    val fileId: String,
    val fileName: String,
    val chatId: Int,
    val chatName: String,
    val messageCount: Int,
    val fileSize: Long
)

class BackupChatsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences =
        application.getSharedPreferences("my_prefs", Context.MODE_PRIVATE)

    private val chatDao = AppDatabase.getInstance(application).chatDao()
    private val messageDao = AppDatabase.getInstance(application).messageDao()
    private val fileDao = AppDatabase.getInstance(application).fileDao()

    val localChats: StateFlow<List<ChatEntity>> = chatDao.getAllChats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _backedUpChatIds = MutableStateFlow<Set<Int>>(emptySet())
    val backedUpChatIds: StateFlow<Set<Int>> = _backedUpChatIds.asStateFlow()

    private val _remoteBackupFiles = MutableStateFlow<Map<Int, DriveBackupFileInfo>>(emptyMap())
    val remoteBackupFiles: StateFlow<Map<Int, DriveBackupFileInfo>> =
        _remoteBackupFiles.asStateFlow()

    var userEmail by mutableStateOf<String?>(prefs.getString("google_user_email", null))
        private set

    var lastBackupTime by mutableStateOf<String?>(prefs.getString("google_last_backup_time", null))
        private set

    var isBackingUp by mutableStateOf(false)
        private set

    var isRestoring by mutableStateOf(false)
        private set

    var isFetchingBackups by mutableStateOf(false)
        private set

    var currentProgressText by mutableStateOf("")
        private set

    var currentProgressFraction by mutableFloatStateOf(0f)
        private set

    fun getGoogleSignInClient(context: Context): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_APPDATA))
            .build()
        return GoogleSignIn.getClient(context, gso)
    }

    fun checkExistingSignIn(context: Context) {
        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (account != null && account.email != null) {
            val email = account.email
            userEmail = email
            prefs.edit { putString("google_user_email", email) }
        }
    }

    fun onSignInSuccess(account: GoogleSignInAccount) {
        val email = account.email
        userEmail = email
        prefs.edit { putString("google_user_email", email) }
    }

    fun signOut(context: Context) {
        getGoogleSignInClient(context).signOut().addOnCompleteListener {
            userEmail = null
            prefs.edit { remove("google_user_email") }
            Toast.makeText(context, "Signed out of Google Account", Toast.LENGTH_SHORT).show()
        }
    }

    fun loadRemoteBackups(context: Context) {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return
        isFetchingBackups = true
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val credential = GoogleAccountCredential.usingOAuth2(
                        context,
                        Collections.singleton(DriveScopes.DRIVE_APPDATA)
                    )
                    credential.selectedAccount = account.account

                    val driveService = Drive.Builder(
                        NetHttpTransport(),
                        GsonFactory.getDefaultInstance(),
                        credential
                    ).setApplicationName("ChatBuilder").build()

                    val result = driveService.files().list()
                        .setSpaces("appDataFolder")
                        .setQ("trashed = false and name contains '.zip'")
                        .setFields("files(id, name, size, appProperties)")
                        .execute()

                    val backedUpIds = mutableSetOf<Int>()
                    val remoteFilesMap = mutableMapOf<Int, DriveBackupFileInfo>()

                    Log.e("DriveDebug", "Total remote files found: ${result.files?.size ?: 0}")
                    for (driveModelFile in result.files.orEmpty()) {
                        val props = driveModelFile.appProperties
                        Log.e(
                            "DriveDebug",
                            "File name: ${driveModelFile.name}, appProperties: $props"
                        )

                        val chatIdStr = props?.get("chatid")
                        val chatId = chatIdStr?.toString()?.toIntOrNull() ?: 0
                        val chatName = props?.get("chatname")?.toString()
                            ?: driveModelFile.name.substringBefore("_")
                        val messageCount =
                            props?.get("messagecount")?.toString()?.toIntOrNull() ?: 0
                        val fileSize = driveModelFile.size?.toLong() ?: 0L

                        if (chatId > 0) {
                            val localMsgCount = messageDao.getAllMessages(chatId).size
                            if (localMsgCount == messageCount) {
                                backedUpIds.add(chatId)
                            }
                            remoteFilesMap[chatId] = DriveBackupFileInfo(
                                fileId = driveModelFile.id,
                                fileName = driveModelFile.name,
                                chatId = chatId,
                                chatName = chatName,
                                messageCount = messageCount,
                                fileSize = fileSize
                            )
                        }
                    }

                    _backedUpChatIds.value = backedUpIds
                    _remoteBackupFiles.value = remoteFilesMap
                } catch (e: Exception) {
                    Log.e("DriveLoadBackups", "Failed to load remote backups", e)
                } finally {
                    withContext(Dispatchers.Main) {
                        isFetchingBackups = false
                    }
                }
            }
        }
    }

    fun loadAndShowBackupAd(
        context: Context,
        onAdFinished: () -> Unit,
        onFailed: (String) -> Unit
    ) {
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            "ca-app-pub-2813592783630195/8770702490",
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    var rewardEarned = false
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            if (rewardEarned) onAdFinished()
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            onFailed(adError.message)
                        }
                    }
                    ad.show(context as Activity) {
                        rewardEarned = true
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    onFailed(loadAdError.message)
                }
            }
        )
    }

    fun backupAllChatsToDrive(context: Context, isPremium: Boolean) {
        incrementFreeBackupCount()
        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (account == null) {
            Toast.makeText(context, "Please sign in to Google first", Toast.LENGTH_SHORT).show()
            return
        }

        val isOwner = (account.email == OWNER_EMAIL)
        val effectivePremium = isPremium || isOwner

        if (!effectivePremium) {
            isBackingUp = true
            currentProgressText = "Loading reward ad..."
            currentProgressFraction = 0.02f
            loadAndShowBackupAd(
                context,
                onAdFinished = {
                    val currentAccount = GoogleSignIn.getLastSignedInAccount(context)
                    if (currentAccount != null) {
                        startBatchBackup(context, currentAccount)
                    }
                },
                onFailed = {
                    isBackingUp = false
                    Toast.makeText(context, "Ad failed to load: $it", Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            startBatchBackup(context, account)
        }
    }

    private fun startBatchBackup(context: Context, account: GoogleSignInAccount) {
        isBackingUp = true
        currentProgressText = "Preparing backup..."
        currentProgressFraction = 0.05f

        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    val credential = GoogleAccountCredential.usingOAuth2(
                        context,
                        Collections.singleton(DriveScopes.DRIVE_APPDATA)
                    )
                    credential.selectedAccount = account.account

                    val driveService = Drive.Builder(
                        NetHttpTransport(),
                        GsonFactory.getDefaultInstance(),
                        credential
                    ).setApplicationName("ChatBuilder").build()

                    // Step 1: Clear existing Drive appDataFolder files for a fresh batch
                    withContext(Dispatchers.Main) {
                        currentProgressText = "Syncing Google Drive storage..."
                    }
                    val oldFiles = driveService.files().list()
                        .setSpaces("appDataFolder")
                        .setQ("trashed = false")
                        .execute()
                    for (oldFile in oldFiles.files.orEmpty()) {
                        try {
                            driveService.files().delete(oldFile.id).execute()
                        } catch (_: Exception) {
                        }
                    }

                    // Step 2: Backup each local chat
                    val chats = chatDao.getAllChatEntities()
                    val totalChats = chats.size.coerceAtLeast(1)
                    val externalDir = context.getExternalFilesDir(null)
                    val iconsDir = File(context.filesDir, "icons")

                    chats.forEachIndexed { index, chat ->
                        val chatNum = index + 1
                        withContext(Dispatchers.Main) {
                            currentProgressText =
                                "Backing up Chat $chatNum of $totalChats: '${chat.name}'..."
                            currentProgressFraction =
                                0.1f + (0.8f * (chatNum.toFloat() / totalChats))
                        }

                        val randomChar = (1..5).map { ('a'..'z').random() }.joinToString("")
                        val safeChatName = chat.name.replace(Regex("[^a-zA-Z0-9]"), "")
                        val zipFileName = "${safeChatName}_${chat.chatid}_$randomChar.zip"

                        val backupZip = File(context.cacheDir, zipFileName)
                        if (backupZip.exists()) backupZip.delete()

                        val messages = messageDao.getAllMessages(chat.chatid)
                        val mediaFiles = fileDao.getFilesByChatId(chat.chatid)

                        ZipOutputStream(FileOutputStream(backupZip)).use { zos ->
                            val chatJson = Json.encodeToString(ChatEntity.serializer(), chat)
                            zos.putNextEntry(ZipEntry("chat_entity.json"))
                            zos.write(chatJson.toByteArray(Charsets.UTF_8))
                            zos.closeEntry()

                            val messagesJson = Json.encodeToString(
                                ListSerializer(MessageEntity.serializer()),
                                messages
                            )
                            zos.putNextEntry(ZipEntry("messages.json"))
                            zos.write(messagesJson.toByteArray(Charsets.UTF_8))
                            zos.closeEntry()

                            val filesJson = Json.encodeToString(
                                ListSerializer(FileEntity.serializer()),
                                mediaFiles
                            )
                            zos.putNextEntry(ZipEntry("files.json"))
                            zos.write(filesJson.toByteArray(Charsets.UTF_8))
                            zos.closeEntry()

                            val iconFile = File(iconsDir, "icon${chat.chatid}.jpg")
                            if (iconFile.exists()) {
                                addFileToZip(zos, iconFile, "profile_icon.jpg")
                            }

                            if (externalDir != null) {
                                for (f in mediaFiles) {
                                    val mFile = File(externalDir, f.filename)
                                    if (mFile.exists()) {
                                        addFileToZip(zos, mFile, "media/${f.filename}")
                                    }
                                }
                            }
                        }

                        // Upload to Google Drive AppData
                        val appProperties = mutableMapOf<String, String>(
                            "chatid" to chat.chatid.toString(),
                            "chatname" to chat.name,
                            "messagecount" to messages.size.toString(),
                            "totalsize" to backupZip.length().toString()
                        )

                        val fileMetadata = com.google.api.services.drive.model.File().apply {
                            name = zipFileName
                            parents = Collections.singletonList("appDataFolder")
                            set("appProperties", appProperties)
                        }

                        val mediaContent = FileContent("application/zip", backupZip)
                        driveService.files().create(fileMetadata, mediaContent).execute()

                        backupZip.delete()
                    }

                    true
                } catch (e: Exception) {
                    Log.e("DriveBatchBackup", "Batch backup failed", e)
                    false
                }
            }

            isBackingUp = false
            if (success) {
                val nowFormatted =
                    SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date())
                lastBackupTime = nowFormatted
                prefs.edit { putString("google_last_backup_time", nowFormatted) }
                Toast.makeText(context, "All chats backed up successfully!", Toast.LENGTH_SHORT)
                    .show()
                loadRemoteBackups(context)
            } else {
                Toast.makeText(
                    context,
                    "Backup failed. Please check internet connection.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun restoreAllChatsFromDrive(context: Context) {
        incrementFreeRestoreCount()
        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (account == null) {
            Toast.makeText(context, "Please sign in to Google first", Toast.LENGTH_SHORT).show()
            return
        }

        isRestoring = true
        currentProgressText = "Searching for backups in Google Drive..."
        currentProgressFraction = 0.1f

        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    val credential = GoogleAccountCredential.usingOAuth2(
                        context,
                        Collections.singleton(DriveScopes.DRIVE_APPDATA)
                    )
                    credential.selectedAccount = account.account

                    val driveService = Drive.Builder(
                        NetHttpTransport(),
                        GsonFactory.getDefaultInstance(),
                        credential
                    ).setApplicationName("ChatBuilder").build()

                    val result = driveService.files().list()
                        .setSpaces("appDataFolder")
                        .setQ("trashed = false and name contains '.zip'")
                        .setFields("files(id, name, size, appProperties)")
                        .execute()

                    val remoteFiles = result.files.orEmpty()
                    if (remoteFiles.isEmpty()) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                "No backup files found in your Google Drive",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return@withContext false
                    }

                    val externalDir = context.getExternalFilesDir(null)
                    val iconsDir = File(context.filesDir, "icons")
                    if (!iconsDir.exists()) iconsDir.mkdirs()

                    val totalFiles = remoteFiles.size
                    remoteFiles.forEachIndexed { index, driveFile ->
                        val fileNum = index + 1
                        val chatNameProp = driveFile.appProperties?.get("chatname")
                            ?: driveFile.name.substringBefore("_")

                        withContext(Dispatchers.Main) {
                            currentProgressText =
                                "Restoring Chat $fileNum of $totalFiles: '$chatNameProp'..."
                            currentProgressFraction =
                                0.1f + (0.8f * (fileNum.toFloat() / totalFiles))
                        }

                        val tempZip = File(context.cacheDir, "temp_restore_${driveFile.id}.zip")
                        if (tempZip.exists()) tempZip.delete()

                        FileOutputStream(tempZip).use { output ->
                            driveService.files().get(driveFile.id).executeMediaAndDownloadTo(output)
                        }

                        var restoredChatEntity: ChatEntity? = null
                        var restoredMessages: List<MessageEntity> = emptyList()
                        var restoredFiles: List<FileEntity> = emptyList()

                        ZipInputStream(FileInputStream(tempZip)).use { zis ->
                            var entry: ZipEntry? = zis.nextEntry
                            while (entry != null) {
                                val name = entry.name
                                when {
                                    name == "chat_entity.json" -> {
                                        val jsonStr = zis.bufferedReader().readText()
                                        restoredChatEntity =
                                            Json.decodeFromString(ChatEntity.serializer(), jsonStr)
                                    }

                                    name == "messages.json" -> {
                                        val jsonStr = zis.bufferedReader().readText()
                                        restoredMessages = Json.decodeFromString(
                                            ListSerializer(MessageEntity.serializer()),
                                            jsonStr
                                        )
                                    }

                                    name == "files.json" -> {
                                        val jsonStr = zis.bufferedReader().readText()
                                        restoredFiles = Json.decodeFromString(
                                            ListSerializer(FileEntity.serializer()),
                                            jsonStr
                                        )
                                    }

                                    name.startsWith("media/") && externalDir != null -> {
                                        val mediaFileName = name.removePrefix("media/")
                                        if (mediaFileName.isNotBlank()) {
                                            val targetFile = File(externalDir, mediaFileName)
                                            if (targetFile.exists()) targetFile.delete()
                                            FileOutputStream(targetFile).use { out -> zis.copyTo(out) }
                                        }
                                    }
                                }
                                entry = zis.nextEntry
                            }
                        }

                        if (restoredChatEntity != null) {
                            val newChat = restoredChatEntity!!.copy(chatid = 0)
                            val newChatId = chatDao.addOrUpdateChat(newChat).toInt()

                            ZipInputStream(FileInputStream(tempZip)).use { zis ->
                                var entry: ZipEntry? = zis.nextEntry
                                while (entry != null) {
                                    if (entry.name == "profile_icon.jpg") {
                                        val iconFile = File(iconsDir, "icon$newChatId.jpg")
                                        if (iconFile.exists()) iconFile.delete()
                                        FileOutputStream(iconFile).use { out -> zis.copyTo(out) }
                                    }
                                    entry = zis.nextEntry
                                }
                            }

                            // Remap files to newChatId and insert into Room fileDao
                            val fileIdMap = mutableMapOf<Int, Int>()
                            if (restoredFiles.isNotEmpty()) {
                                for (f in restoredFiles) {
                                    val oldFileId = f.fileid
                                    val newFileEntity = f.copy(fileid = 0, chatid = newChatId)
                                    val newFileId = fileDao.addFile(newFileEntity).toInt()
                                    if (oldFileId > 0) {
                                        fileIdMap[oldFileId] = newFileId
                                    }
                                }
                            }

                            // Remap messages to newChatId and remapped fileId
                            if (restoredMessages.isNotEmpty()) {
                                val mappedMessages = restoredMessages.map { m ->
                                    val remappedFileId = if (m.fileId != null) fileIdMap[m.fileId]
                                        ?: m.fileId else null
                                    m.copy(
                                        messageId = 0,
                                        chatid = newChatId,
                                        fileId = remappedFileId
                                    )
                                }
                                messageDao.insertMessages(mappedMessages)
                            }
                        }

                        tempZip.delete()
                    }

                    true
                } catch (e: Exception) {
                    Log.e("DriveBatchRestore", "Batch restore failed", e)
                    false
                }
            }

            isRestoring = false
            if (success) {
                Toast.makeText(
                    context,
                    "All chats restored successfully!",
                    Toast.LENGTH_LONG
                ).show()
                loadRemoteBackups(context)
            } else {
                Toast.makeText(context, "Restore failed. Please try again.", Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }

    fun backupSingleChatToDrive(context: Context, chat: ChatEntity) {
        backupAllChatsToDrive(context, isPremium = false)
    }

    fun restoreSingleChatFromDrive(context: Context, fileId: String) {
        restoreAllChatsFromDrive(context)
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryName: String) {
        FileInputStream(file).use { fis ->
            val entry = ZipEntry(entryName)
            zos.putNextEntry(entry)
            fis.copyTo(zos)
            zos.closeEntry()
        }
    }

    fun incrementFreeBackupCount() {
        Thread {
            try {
                val url = URL(
                    "https://abacus.jasoncameron.dev/hit/" +
                            "com.vinaykpro.chatbuilder/freebackup"
                )

                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                connection.inputStream.close()
                connection.disconnect()

            } catch (e: Exception) {
                Log.e("Abacus", "Failed to increment backup count", e)
            }
        }.start()
    }

    fun incrementFreeRestoreCount() {
        Thread {
            try {
                val url = URL(
                    "https://abacus.jasoncameron.dev/hit/" +
                            "com.vinaykpro.chatbuilder/freerestore"
                )

                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                connection.inputStream.close()
                connection.disconnect()

            } catch (e: Exception) {
                Log.e("Abacus", "Failed to increment restore count", e)
            }
        }.start()
    }
}
