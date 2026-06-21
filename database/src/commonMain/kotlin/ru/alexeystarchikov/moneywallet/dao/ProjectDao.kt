package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RawQuery
import androidx.room3.RoomRawQuery
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.models.Project
import kotlin.uuid.Uuid

@Dao
interface ProjectDao {
    @Insert
    suspend fun add(project: Project)

    @Update
    suspend fun update(project: Project)

    @Delete
    suspend fun delete(project: Project)

    @Query("SELECT * FROM Project WHERE ProjectID=:id")
    suspend fun get(id: Uuid?): Project?

    @get:Query("SELECT * FROM Project ORDER BY FullName")
    val all: Flow<List<Project>>

    @Query("SELECT * FROM Project ORDER BY FullName")
    suspend fun all(): List<Project>

    @RawQuery(observedEntities = [Project::class])
    fun queryFts(query: RoomRawQuery): Flow<List<Project>>

    fun query(query: String): Flow<List<Project>> {
        if (query.isBlank()) return all
        return queryFts(
            RoomRawQuery(
                "SELECT Project.* FROM Project INNER JOIN ProjectFts ON Project.ProjectID = ProjectFts.id WHERE ProjectFts MATCH ? ORDER BY Project.FullName"
            ) { it.bindText(1, query) }
        )
    }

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
    fun getStructured(): Flow<List<ProjectWithLevel>>

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:projectId ORDER BY Name")
    suspend fun getSubProjects(projectId: Uuid): List<Project>

    @Query("WITH RECURSIVE project_levels(n, Level) AS (SELECT ProjectID, 0 AS Level FROM Project WHERE ParentProjectProjectID IS NULL UNION ALL SELECT ProjectID, project_levels.Level+1 FROM Project JOIN project_levels ON Project.ParentProjectProjectID=project_levels.n) select Level from project_levels where project_levels.n=:projectId")
    suspend fun getLevel(projectId: Uuid): Int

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
    suspend fun getProjectsWithIncorrectFullName(): List<Project>
}
