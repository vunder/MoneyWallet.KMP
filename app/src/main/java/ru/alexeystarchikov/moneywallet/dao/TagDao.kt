package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.TagTransaction
import java.util.*

@Dao
abstract class TagDao {
    fun add(tag: Tag) {
        tag.id = UUID.randomUUID()
        addTag(tag)
    }

    @Insert
    protected abstract fun addTag(tag: Tag)

    @Update
    abstract fun update(tag: Tag)

    @Delete
    abstract fun delete(tag: Tag)

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun removeTag(transactionId: UUID, tag: String)

    @Query("DELETE FROM TagScheduledTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun removeScheduledTag(transactionId: UUID, tag: String)

    @Query("DELETE FROM Tags WHERE Name=:tag")
    abstract fun removeTag(tag: String)

    @Query("SELECT EXISTS(SELECT Id FROM Tags)")
    abstract fun hasItems(): Boolean

    @Query("SELECT * FROM Tags ORDER BY Name")
    abstract fun all(): List<Tag>

    @Query("SELECT * FROM Tags ORDER BY Name")
    abstract fun allFlow(): Flow<List<Tag>>

    @Query("SELECT Name FROM Tags ORDER BY Name")
    abstract fun allNamesFlow(): Flow<List<String>>

    @Query("SELECT * FROM Tags ORDER BY Name")
    abstract fun observeAll(): Flow<List<Tag>>

    @Query("SELECT * FROM Tags WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun queryAll(query: String): Flow<List<Tag>>

    @get:Query("SELECT Name FROM Tags ORDER BY Name")
    abstract val allTags: List<String>

    @get:Query("SELECT Name FROM Tags ORDER BY Name")
    abstract val allTagsFlow: Flow<List<String>>

    @Query("SELECT Name FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=:transactionId")
    abstract fun getTags(transactionId: UUID): List<String>

    @Query("SELECT Name FROM Tags INNER JOIN TagScheduledTransaction ON TagScheduledTransaction.TagId=Tags.Id AND TagScheduledTransaction.TransactionId=:transactionId")
    abstract fun getScheduledTags(transactionId: UUID): List<String>

    fun addTag(transactionId: UUID, tag: String) =
        addTagInternal(UUID.randomUUID(), transactionId, tag)

    fun addScheduledTag(transactionId: UUID, tag: String) =
        addScheduledTagInternal(UUID.randomUUID(), transactionId, tag)

    fun addHistoryScheduledTag(transactionId: UUID, tag: String) =
        addHistoryScheduledTagInternal(UUID.randomUUID(), transactionId, tag)

    @Query("INSERT INTO TagTransaction (Id, TransactionId, TagId) VALUES(:id, :transactionId, (SELECT Id FROM Tags WHERE Name=:tag))")
    protected abstract fun addTagInternal(id: UUID, transactionId: UUID, tag: String)

    @Query("INSERT INTO TagScheduledTransaction (Id, TransactionId, TagId) VALUES(:id, :transactionId, (SELECT Id FROM Tags WHERE Name=:tag))")
    protected abstract fun addScheduledTagInternal(id: UUID, transactionId: UUID, tag: String)

    @Query("INSERT INTO HistoryScheduledTag (Id, TransactionId, Tag) VALUES(:id, :transactionId, :tag)")
    protected abstract fun addHistoryScheduledTagInternal(id: UUID, transactionId: UUID, tag: String)

    @Insert
    protected abstract fun addTagTransaction(tagTransaction: TagTransaction)

    @Query("SELECT * FROM Tags WHERE Id=:tagId")
    abstract operator fun get(tagId: UUID): Tag?

    @Query("SELECT EXISTS(SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun hasTag(tag: String): Boolean

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId")
    abstract fun clear(transactionId: UUID)
}
