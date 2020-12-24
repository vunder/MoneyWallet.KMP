package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.models.Tag

@Dao
interface TagDao {
    @Insert
    fun insert(tag: Tag): Long

    @Update
    fun update(tag: Tag)

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    fun removeTag(transactionId: Int, tag: String)

    @Query("DELETE FROM Tags WHERE Name=:tag")
    fun removeTag(tag: String)

    @Query("SELECT EXISTS(SELECT Id FROM Tags)")
    fun hasItems(): Boolean

    @Query("SELECT * FROM Tags ORDER BY Name")
    fun all(): List<Tag>

    @Query("SELECT * FROM Tags ORDER BY Name")
    fun observeAll(): Flow<List<Tag>>

    @get:Query("SELECT Name FROM Tags ORDER BY Name")
    val allTags: List<String>

    @Query("SELECT Name FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=:transactionId")
    fun getTags(transactionId: Int): List<String>

    @Query("INSERT INTO TagTransaction (TransactionId, TagId, SyncId) VALUES(:transactionId, (SELECT Id FROM Tags WHERE Name=:tag), (" + DatabaseHelper.newGuidSql + "))")
    fun addTag(transactionId: Int, tag: String)

    @Query("SELECT * FROM Tags WHERE Id=:tagId")
    operator fun get(tagId: Int): Tag?

    @Query("SELECT COUNT(*) <= 0 FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND Tags.Name=:tag")
    fun isTagNotUsing(tag: String): Boolean

    @Query("SELECT EXISTS(SELECT Id FROM Tags WHERE Name=:tag)")
    fun hasTag(tag: String): Boolean

    @Query("SELECT COUNT(*) FROM Tags WHERE Id=:tagId")
    fun tagUsage(tagId: Int): Int
}
