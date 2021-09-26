package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Project

@Dao
abstract class ProjectDao {
    fun add(project: Project): Int {
        project.id = lastId() + 1
        addProject(project)
        return project.id
    }

    @Query("SELECT ProjectID from Project ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastId(): Int

    @Insert
    protected abstract fun addProject(project: Project)

    @Update
    abstract fun update(project: Project)

    @Delete
    abstract fun delete(project: Project)

    @Query("SELECT * FROM Project WHERE ProjectID=:id")
    abstract operator fun get(id: Int?): Project?

    @Query("SELECT * FROM Project ORDER BY FullName")
    abstract fun all(): List<Project>

    @get:Query("SELECT * FROM Project ORDER BY FullName")
    abstract val allLive: LiveData<List<Project>>

    @get:Query("SELECT * FROM Project ORDER BY FullName")
    abstract val all: Flow<List<Project>>

    @Query("SELECT EXISTS(SELECT ProjectID FROM Project)")
    abstract fun hasItems(): Boolean

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :query || '%' ORDER BY FullName")
    abstract fun getAll(query: String): LiveData<List<Project>>

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :query || '%' ORDER BY FullName")
    abstract fun getAllFlow(query: String): Flow<List<Project>>

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID IS NULL AND Name LIKE '%' || :name || '%'")
    abstract fun find(name: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID IS NULL AND Name LIKE :name")
    abstract fun findExact(name: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:parentId AND Name LIKE '%' || :name || '%'")
    abstract fun find(name: String, parentId: Int): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:parentId AND Name LIKE :name")
    abstract fun findExact(name: String, parentId: Int): Project?

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :fullname || '%'")
    abstract fun findFullname(fullname: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:projectId ORDER BY Name")
    abstract fun getSubProjects(projectId: Int): List<Project>

    @Query("WITH RECURSIVE project_levels(n, Level) AS (SELECT ProjectID, 0 AS Level FROM Project WHERE ParentProjectProjectID IS NULL UNION ALL SELECT ProjectID, project_levels.Level+1 FROM Project JOIN project_levels ON Project.ParentProjectProjectID=project_levels.n) select Level from project_levels where project_levels.n=:projectId")
    abstract fun getLevel(projectId: Int): Int
}
