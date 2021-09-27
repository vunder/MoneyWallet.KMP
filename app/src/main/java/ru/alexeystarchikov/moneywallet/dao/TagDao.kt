package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.TagTransaction

@Dao
abstract class TagDao {
    fun insert(tag: Tag): Int {
        tag.id = lastTagId() + 1
        addTag(tag)
        return tag.id
    }

    @Query("SELECT Id from Tags ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastTagId(): Int

    @Insert
    protected abstract fun addTag(tag: Tag)

    @Update
    abstract fun update(tag: Tag)

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun removeTag(transactionId: Int, tag: String)

    @Query("DELETE FROM Tags WHERE Name=:tag")
    abstract fun removeTag(tag: String)

    @Query("SELECT EXISTS(SELECT Id FROM Tags)")
    abstract fun hasItems(): Boolean

    @Query("SELECT * FROM Tags ORDER BY Name")
    abstract fun all(): List<Tag>

    @Query("SELECT * FROM Tags ORDER BY Name")
    abstract fun observeAll(): Flow<List<Tag>>

    @Query("SELECT * FROM Tags WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun queryAll(query: String): Flow<List<Tag>>

    @get:Query("SELECT Name FROM Tags ORDER BY Name")
    abstract val allTags: List<String>

    @Query("SELECT Name FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=:transactionId")
    abstract fun getTags(transactionId: Int): List<String>

    fun addTag(transactionId: Int, tag: String) =
        addTagInternal(lastTagTransactionId() + 1, transactionId, tag)

    @Query("INSERT INTO TagTransaction (Id, TransactionId, TagId, SyncId) VALUES(:id, :transactionId, (SELECT Id FROM Tags WHERE Name=:tag), (" + DatabaseHelper.newGuidSql + "))")
    protected abstract fun addTagInternal(id: Int, transactionId: Int, tag: String)

    @Query("SELECT Id from TagTransaction ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastTagTransactionId(): Int

    @Insert
    protected abstract fun addTagTransaction(tagTransaction: TagTransaction)

    @Query("SELECT * FROM Tags WHERE Id=:tagId")
    abstract operator fun get(tagId: Int): Tag?

    @Query("SELECT COUNT(*) <= 0 FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND Tags.Name=:tag")
    abstract fun isTagNotUsing(tag: String): Boolean

    @Query("SELECT EXISTS(SELECT Id FROM Tags WHERE Name=:tag)")
    abstract fun hasTag(tag: String): Boolean

    @Query("SELECT COUNT(*) FROM Tags WHERE Id=:tagId")
    abstract fun tagUsage(tagId: Int): Int
}
