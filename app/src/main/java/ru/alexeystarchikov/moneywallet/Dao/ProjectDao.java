package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.lifecycle.LiveData;
import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Project;

@Dao
public interface ProjectDao {

    @Insert
    long add(Project project);

    @Query("SELECT * FROM Project WHERE ProjectID=:id")
    Project get(int id);

    @Query("SELECT * FROM Project ORDER BY FullName")
    List<Project> all();

    @Query("SELECT * FROM Project ORDER BY FullName")
    LiveData<List<Project>> getAll();

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :query || '%' ORDER BY FullName")
    LiveData<List<Project>> getAll(String query);

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID IS NULL AND Name LIKE '%' || :name || '%'")
    Project find(String name);

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:parentId AND Name LIKE '%' || :name || '%'")
    Project find(String name, int parentId);

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :fullname || '%'")
    Project findFullname(String fullname);

}
