package ru.alexeystarchikov.moneywallet.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "TagTransaction",
        indices = {
                @Index(name = "TagTransactionTagIndex", value = "TagId"),
                @Index(name = "TagTransactionTransactionIndex", value = "TransactionId")
        }
)
public class TagTransaction {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    private int id;
    @ColumnInfo(name = "TagId")
    private int tagId;
    @ColumnInfo(name = "TransactionId")
    private int transactionId;

    public TagTransaction() {
    }

    @Ignore
    public TagTransaction(int tagId, int transactionId) {
        this.tagId = tagId;
        this.transactionId = transactionId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getTagId() {
        return tagId;
    }

    public void setTagId(int value) {
        tagId = value;
    }

    public int getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(int value) {
        transactionId = value;
    }
}
