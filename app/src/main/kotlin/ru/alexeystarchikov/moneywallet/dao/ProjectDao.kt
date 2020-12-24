package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import ru.alexeystarchikov.moneywallet.models.Project

@Dao
interface ProjectDao {
    @Insert
    fun add(project: Project): Long

    @Update
    fun update(project: Project)

    @Delete
    fun delete(project: Project)

    @Query("SELECT * FROM Project WHERE ProjectID=:id")
    operator fun get(id: Int?): Project?

    @Query("SELECT * FROM Project ORDER BY FullName")
    fun all(): List<Project>

    @get:Query("SELECT * FROM Project ORDER BY FullName")
    val all: LiveData<List<Project>>

    @Query("SELECT EXISTS(SELECT ProjectID FROM Project)")
    fun hasItems(): Boolean

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :query || '%' ORDER BY FullName")
    fun getAll(query: String): LiveData<List<Project>>

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID IS NULL AND Name LIKE '%' || :name || '%'")
    fun find(name: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID IS NULL AND Name LIKE :name")
    fun findExact(name: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:parentId AND Name LIKE '%' || :name || '%'")
    fun find(name: String, parentId: Int): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:parentId AND Name LIKE :name")
    fun findExact(name: String, parentId: Int): Project?

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :fullname || '%'")
    fun findFullname(fullname: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:projectId ORDER BY Name")
    fun getSubProjects(projectId: Int): List<Project>

    @Query("WITH RECURSIVE project_levels(n, Level) AS (SELECT ProjectID, 0 AS Level FROM Project WHERE ParentProjectProjectID IS NULL UNION ALL SELECT ProjectID, project_levels.Level+1 FROM Project JOIN project_levels ON Project.ParentProjectProjectID=project_levels.n) select Level from project_levels where project_levels.n=:projectId")
    fun getLevel(projectId: Int): Int
}
