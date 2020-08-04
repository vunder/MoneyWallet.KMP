package ru.alexeystarchikov.moneywallet.Dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import androidx.room.Update;
import ru.alexeystarchikov.moneywallet.models.Project;

@Dao
public interface ProjectDao {

    @Insert
    long add(Project project);

    @Update
    void update(Project project);

    @Delete
    void delete(Project project);

    @Query("SELECT * FROM Project WHERE ProjectID=:id")
    Project get(Integer id);

    @Query("SELECT * FROM Project ORDER BY FullName")
    List<Project> all();

    @Query("SELECT * FROM Project ORDER BY FullName")
    LiveData<List<Project>> getAll();

    @Query("SELECT count(*) > 0 FROM Project")
    Boolean hasItems();

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :query || '%' ORDER BY FullName")
    LiveData<List<Project>> getAll(String query);

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID IS NULL AND Name LIKE '%' || :name || '%'")
    Project find(String name);

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:parentId AND Name LIKE '%' || :name || '%'")
    Project find(String name, int parentId);

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :fullname || '%'")
    Project findFullname(String fullname);

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:projectId ORDER BY Name")
    List<Project> getSubProjects(int projectId);

    @Query("WITH RECURSIVE project_levels(n, Level) AS (SELECT ProjectID, 0 AS Level FROM Project WHERE ParentProjectProjectID IS NULL UNION ALL SELECT ProjectID, project_levels.Level+1 FROM Project JOIN project_levels ON Project.ParentProjectProjectID=project_levels.n) select Level from project_levels where project_levels.n=:projectId")
    int getLevel(int projectId);
}
