package com.vinaykpro.chatbuilder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vinaykpro.chatbuilder.data.local.DateInfo
import com.vinaykpro.chatbuilder.data.local.MessageEntity
import com.vinaykpro.chatbuilder.data.local.UserInfo

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages where chatid = :chatID ORDER BY messageId ASC")
    fun getAllMessages(chatID: Int): List<MessageEntity>

    @Query("SELECT * FROM messages where messageId >= :start and messageId <= :end")
    fun getMessagesInRange(start: Int, end: Int): List<MessageEntity>

    @Query("SELECT messageId FROM messages where chatid = :chatID and message LIKE :text")
    suspend fun getSearchResultsInChat(chatID: Int, text: String): List<Int>

    @Query("SELECT * FROM messages where chatid = :chatID and fileId not null")
    suspend fun getAllMediaMessages(chatID: Int): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY messageId ASC LIMIT :limit")
    suspend fun getMessagesPaged(chatId: Int, limit: Int): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND messageId > :afterMessageId ORDER BY messageId ASC LIMIT :limit")
    suspend fun getNextMessages(chatId: Int, afterMessageId: Int, limit: Int): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND messageId < :beforeMessageId ORDER BY messageId DESC LIMIT :limit")
    suspend fun getPreviousMessages(
        chatId: Int,
        beforeMessageId: Int,
        limit: Int
    ): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE message LIKE :searchTerm LIMIT :limit OFFSET :offset")
    suspend fun search(searchTerm: String, limit: Int, offset: Int): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.Companion.REPLACE)
    suspend fun addMessage(chat: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Query("SELECT DISTINCT userid, username FROM messages WHERE chatid = :chatId AND username IS NOT NULL")
    suspend fun getUsersList(chatId: Int): List<UserInfo>

    @Query("SELECT date, MIN(messageId) AS messageId FROM messages WHERE chatid = :chatId GROUP BY date ORDER BY messageId")
    suspend fun getDatesList(chatId: Int): List<DateInfo>

    @Query("DELETE FROM messages WHERE chatid = :chatId")
    suspend fun deleteMessages(chatId: Int)

    @Query("DELETE FROM messages WHERE chatid IN (:chatIds)")
    suspend fun deleteMessagesBulk(chatIds: Collection<Int>)

    @Query("DELETE FROM messages WHERE messageId IN (:messageIds)")
    suspend fun deleteMessagesByIds(messageIds: Collection<Int>)

    @Query("SELECT * FROM messages WHERE messageId = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: Int): MessageEntity?

    @Query("SELECT * FROM messages WHERE messageId IN (:messageIds)")
    suspend fun getMessagesByIds(messageIds: Collection<Int>): List<MessageEntity>

    @Query("UPDATE messages SET isStarred = :starred WHERE messageId IN (:messageIds)")
    suspend fun updateStarredBulk(messageIds: Collection<Int>, starred: Boolean)

    @Query("SELECT * FROM messages WHERE isStarred = 1 ORDER BY messageId DESC")
    fun getAllStarredMessages(): kotlinx.coroutines.flow.Flow<List<MessageEntity>>

    @Query("SELECT messageId FROM messages ORDER BY messageId DESC LIMIT 1")
    suspend fun getLastMessageId(): Int?
}