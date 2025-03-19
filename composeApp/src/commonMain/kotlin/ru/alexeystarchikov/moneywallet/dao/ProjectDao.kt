package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Project
import kotlin.uuid.Uuid

@Dao
abstract class ProjectDao {
    suspend fun add(project: Project) {
        project.id = Uuid.new()
        addProject(project)
    }

    @Insert
    protected abstract suspend fun addProject(project: Project)

    @Update
    abstract suspend fun update(project: Project)

    @Delete
    abstract suspend fun delete(project: Project)

    @Query("SELECT * FROM Project WHERE ProjectID=:id")
    abstract suspend fun get(id: Uuid?): Project?

    @get:Query("SELECT * FROM Project ORDER BY FullName")
    abstract val all: Flow<List<Project>>

    @Query("SELECT * FROM Project ORDER BY FullName")
    abstract suspend fun all(): List<Project>

    @Query(
        "WITH RECURSIVE\n" +
                "  project_levels(n, Level) AS (\n" +
                "    SELECT ProjectID, 0 AS Level FROM Project WHERE ParentProjectProjectID IS NULL\n" +
                "    UNION ALL\n" +
                "    SELECT ProjectID, project_levels.Level+1 FROM Project JOIN project_levels ON Project.ParentProjectProjectID=project_levels.n\n" +
                "  )\n" +
                "\n" +
                "SELECT Level, Project.* FROM project_levels\n" +
                "JOIN Project ON Project.ProjectID=project_levels.n\n" +
//                "WHERE Project.FullName LIKE '%' || :query || '%'\n" +
                "ORDER BY Project.FullName"
    )
    abstract fun getStructured(): Flow<List<ProjectWithLevel>>

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:projectId ORDER BY Name")
    abstract suspend fun getSubProjects(projectId: Uuid): List<Project>

    @Query("WITH RECURSIVE project_levels(n, Level) AS (SELECT ProjectID, 0 AS Level FROM Project WHERE ParentProjectProjectID IS NULL UNION ALL SELECT ProjectID, project_levels.Level+1 FROM Project JOIN project_levels ON Project.ParentProjectProjectID=project_levels.n) select Level from project_levels where project_levels.n=:projectId")
    abstract suspend fun getLevel(projectId: Uuid): Int

    @Query(
        """
        WITH RECURSIVE
project_tree(Id, Name, FullName_calculated, FullName, Level) AS (
SELECT Project.ProjectID, Project.Name, Project.Name, Project.Name, 0 from Project WHERE ParentProjectProjectID is null
    UNION ALL
    SELECT Project.ProjectID, Project.Name, project_tree.FullName_calculated || ":" || Project.Name, Project.FullName, project_tree.Level+1
      FROM Project JOIN project_tree ON Project.ParentProjectProjectID=project_tree.id WHERE Level<99
)
SELECT Id AS ProjectID, Name, FullName_calculated AS FullName, NULL AS ParentProjectProjectID, NULL AS UserId, "" AS Description FROM project_tree WHERE project_tree.FullName_calculated!=project_tree.FullName
"""
    )
    abstract suspend fun getProjectsWithIncorrectFullName(): List<Project>
}
