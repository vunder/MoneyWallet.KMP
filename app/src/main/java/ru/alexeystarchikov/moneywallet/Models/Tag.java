package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "Tags")
public class Tag {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    private int id;
    @ColumnInfo(name = "Name")
    @NonNull
    private String name;

    public Tag() {
    }

    @Ignore
    public Tag(@NonNull String name) {
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public void setId(int mId) {
        this.id = mId;
    }

    @NonNull
    public String getName() {
        return name;
    }

    public void setName(@NonNull String mName) {
        this.name = mName;
    }
}
