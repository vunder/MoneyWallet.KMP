package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Tag
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Dao
abstract class TagDao {
    fun add(tag: Tag) {
        tag.id = Uuid.new()
        addTag(tag)
    }

    @Insert
    protected abstract fun addTag(tag: Tag)

    @Update
    abstract fun update(tag: Tag)

    @Delete
    abstract fun delete(tag: Tag)

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun removeTag(transactionId: Uuid, tag: String)

    @Query("DELETE FROM TagScheduledTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun removeScheduledTag(transactionId: Uuid, tag: String)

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
    abstract fun getTags(transactionId: Uuid): List<String>

    @Query("SELECT Name FROM Tags INNER JOIN TagScheduledTransaction ON TagScheduledTransaction.TagId=Tags.Id AND TagScheduledTransaction.TransactionId=:transactionId")
    abstract fun getScheduledTags(transactionId: Uuid): List<String>

    fun addTag(transactionId: Uuid, tag: String) =
        addTagInternal(Uuid.new(), transactionId, tag)

    fun addScheduledTag(transactionId: Uuid, tag: String) =
        addScheduledTagInternal(Uuid.new(), transactionId, tag)

    fun addHistoryScheduledTag(transactionId: Uuid, tag: String) =
        addHistoryScheduledTagInternal(Uuid.new(), transactionId, tag)

    @Query("INSERT INTO TagTransaction (Id, TransactionId, TagId) VALUES(:id, :transactionId, (SELECT Id FROM Tags WHERE Name=:tag))")
    protected abstract fun addTagInternal(id: Uuid, transactionId: Uuid, tag: String)

    @Query("INSERT INTO TagScheduledTransaction (Id, TransactionId, TagId) VALUES(:id, :transactionId, (SELECT Id FROM Tags WHERE Name=:tag))")
    protected abstract fun addScheduledTagInternal(id: Uuid, transactionId: Uuid, tag: String)

    @Query("INSERT INTO HistoryScheduledTag (Id, TransactionId, Tag) VALUES(:id, :transactionId, :tag)")
    protected abstract fun addHistoryScheduledTagInternal(id: Uuid, transactionId: Uuid, tag: String)

    @Query("SELECT * FROM Tags WHERE Id=:tagId")
    abstract operator fun get(tagId: Uuid): Tag?

    @Query("SELECT EXISTS(SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun hasTag(tag: String): Boolean

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId")
    abstract fun clear(transactionId: Uuid)
}
