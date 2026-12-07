package com.vinaykpro.chatbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vinaykpro.chatbuilder.data.local.FileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FileDao {
    @Query("SELECT * FROM files WHERE chatid = :chatid")
    fun getFilesByChatId(chatid: Int): List<FileEntity>

    @Query("SELECT * FROM files WHERE chatid IN (:chatIds)")
    suspend fun getFilesByChatIds(chatIds: Collection<Int>): List<FileEntity>

    @Insert(onConflict = OnConflictStrategy.Companion.REPLACE)
    suspend fun addFile(file: FileEntity): Long

    @Insert(onConflict = OnConflictStrategy.Companion.REPLACE)
    suspend fun addFiles(files: List<FileEntity>): List<Long>

    @Query("DELETE FROM files WHERE chatid = :chatId")
    suspend fun deleteAllFiles(chatId: Int)

    @Query("DELETE FROM files WHERE chatid IN (:chatIds)")
    suspend fun deleteFilesBulk(chatIds: Collection<Int>)

    @Query("SELECT * FROM files WHERE fileid = :fileId LIMIT 1")
    suspend fun getFileById(fileId: Int): FileEntity?

    @Query("DELETE FROM files WHERE fileid = :fileId")
    suspend fun deleteFileById(fileId: Int)

    @Query("SELECT * FROM files")
    fun getAllFiles(): Flow<List<FileEntity>>
}