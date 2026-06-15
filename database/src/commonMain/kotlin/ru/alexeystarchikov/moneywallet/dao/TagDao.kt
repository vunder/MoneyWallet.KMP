package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Tag
import kotlin.uuid.Uuid

@Dao
interface TagDao {
    @Insert
    suspend fun addTag(tag: Tag)

    @Update
    suspend fun update(tag: Tag)

    @Delete
    suspend fun delete(tag: Tag)

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    suspend fun removeTag(transactionId: Uuid, tag: String)

    @Query("DELETE FROM TagScheduledTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    suspend fun removeScheduledTag(transactionId: Uuid, tag: String)

    @Query("SELECT * FROM Tags ORDER BY Name")
    suspend fun all(): List<Tag>

    @Query("SELECT * FROM Tags ORDER BY Name")
    fun allFlow(): Flow<List<Tag>>

    @Query("SELECT Name FROM Tags ORDER BY Name")
    fun allNamesFlow(): Flow<List<String>>

    @Query("SELECT * FROM Tags WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    fun queryAll(query: String): Flow<List<Tag>>

    @get:Query("SELECT Name FROM Tags ORDER BY Name")
    val allTagsFlow: Flow<List<String>>

    @Query("SELECT Name FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=:transactionId")
    suspend fun getTags(transactionId: Uuid): List<String>

    @Query("SELECT Name FROM Tags INNER JOIN TagScheduledTransaction ON TagScheduledTransaction.TagId=Tags.Id AND TagScheduledTransaction.TransactionId=:transactionId")
    suspend fun getScheduledTags(transactionId: Uuid): List<String>

    @Query("INSERT INTO TagTransaction (Id, TransactionId, TagId) VALUES(:id, :transactionId, (SELECT Id FROM Tags WHERE Name=:tag))")
    suspend fun addTransactionTag(id: Uuid, transactionId: Uuid, tag: String)

    @Query("INSERT INTO TagScheduledTransaction (Id, TransactionId, TagId) VALUES(:id, :transactionId, (SELECT Id FROM Tags WHERE Name=:tag))")
    suspend fun addScheduledTransactionTag(id: Uuid, transactionId: Uuid, tag: String)

    @Query("INSERT INTO HistoryScheduledTag (Id, TransactionId, Tag) VALUES(:id, :transactionId, :tag)")
    suspend fun addHistoryScheduledTransactionTag(id: Uuid, transactionId: Uuid, tag: String)

    @Query("SELECT * FROM Tags WHERE Id=:tagId")
    suspend fun get(tagId: Uuid): Tag?

    @Query("SELECT EXISTS(SELECT Id FROM Tags WHERE Name=:tag)")
    suspend fun hasTag(tag: String): Boolean

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId")
    suspend fun clear(transactionId: Uuid)
}
