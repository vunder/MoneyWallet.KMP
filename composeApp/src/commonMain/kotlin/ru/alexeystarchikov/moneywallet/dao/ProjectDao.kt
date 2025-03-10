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
    fun add(project: Project) {
        project.id = Uuid.new()
        addProject(project)
    }

    @Insert
    protected abstract fun addProject(project: Project)

    @Update
    abstract fun update(project: Project)

    @Delete
    abstract fun delete(project: Project)

    @Query("SELECT * FROM Project WHERE ProjectID=:id")
    abstract operator fun get(id: Uuid?): Project?

    @get:Query("SELECT * FROM Project ORDER BY FullName")
    abstract val all: Flow<List<Project>>

    @Query("SELECT EXISTS(SELECT ProjectID FROM Project)")
    abstract fun hasItems(): Boolean

    @Query("SELECT * FROM Project ORDER BY FullName")
    abstract fun all(): List<Project>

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

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID IS NULL AND Name LIKE '%' || :name || '%'")
    abstract fun find(name: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID IS NULL AND Name LIKE :name")
    abstract fun findExact(name: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:parentId AND Name LIKE '%' || :name || '%'")
    abstract fun find(name: String, parentId: Uuid): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:parentId AND Name LIKE :name")
    abstract fun findExact(name: String, parentId: Uuid): Project?

    @Query("SELECT * FROM Project WHERE FullName LIKE '%' || :fullname || '%'")
    abstract fun findFullname(fullname: String): Project?

    @Query("SELECT * FROM Project WHERE ParentProjectProjectID=:projectId ORDER BY Name")
    abstract fun getSubProjects(projectId: Uuid): List<Project>

    @Query("WITH RECURSIVE project_levels(n, Level) AS (SELECT ProjectID, 0 AS Level FROM Project WHERE ParentProjectProjectID IS NULL UNION ALL SELECT ProjectID, project_levels.Level+1 FROM Project JOIN project_levels ON Project.ParentProjectProjectID=project_levels.n) select Level from project_levels where project_levels.n=:projectId")
    abstract fun getLevel(projectId: Uuid): Int

    @RawQuery(observedEntities = [Project::class])
    abstract fun query(query: RoomRawQuery): List<Project>
}
