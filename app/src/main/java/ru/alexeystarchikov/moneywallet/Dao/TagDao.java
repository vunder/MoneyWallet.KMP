package ru.alexeystarchikov.moneywallet.Dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.models.Tag;

@Dao
public interface TagDao {
    @Insert
    long insert(Tag tag);

    @Query("DELETE FROM TagTransaction WHERE TransactionId=:transactionId AND TagId IN (SELECT Id FROM Tags WHERE Name=:tag)")
    void removeTag(int transactionId, String tag);

    @Query("DELETE FROM Tags WHERE Name=:tag")
    void removeTag(String tag);

    @Query("SELECT COUNT(*) > 0 FROM Tags")
    Boolean hasItems();

    @Query("SELECT * FROM Tags ORDER BY Name")
    List<Tag> all();

    @Query("SELECT Name FROM Tags ORDER BY Name")
    List<String> getAllTags();

    @Query("SELECT Name FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND TagTransaction.TransactionId=:transactionId")
    List<String> getTags(int transactionId);

    @Query("INSERT INTO TagTransaction (TransactionId, TagId) VALUES(:transactionId, (SELECT Id FROM Tags WHERE Name=:tag))")
    void addTag(int transactionId, String tag);

    @Query("SELECT * FROM Tags WHERE Id=:tagId")
    Tag get(int tagId);

    @Query("SELECT COUNT(*) <= 0 FROM Tags INNER JOIN TagTransaction ON TagTransaction.TagId=Tags.Id AND Tags.Name=:tag")
    boolean tagIsNotUsing(String tag);
}
