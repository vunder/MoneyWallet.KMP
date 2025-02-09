package ru.alexeystarchikov.moneywallet.models

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class ProjectUnitTest {
    @Test
    fun equals_with_null_false() {
        val project = Project()
        Assertions.assertFalse(project.equals(null))
    }

    @Test
    fun equals_false() {
        val project1 = Project()
        project1.id = Uuid.new()
        val project2 = Project()
        project2.id = Uuid.new()
        Assertions.assertFalse(project1 == project2)
        Assertions.assertFalse(project2 == project1)
    }

    @Test
    fun equals_true() {
        val project1 = Project()
        val id = Uuid.new()
        project1.id = Uuid.parse(id.toString())
        val project2 = Project()
        project2.id = Uuid.parse(id.toString())
        Assertions.assertTrue(project1 == project2)
        Assertions.assertTrue(project2 == project1)
    }

    @Test
    fun equals_with_self_true() {
        val project = Project(Uuid.new())
        Assertions.assertEquals(project, project)
    }

    private var mProjects: MutableList<Project?> = ArrayList()
    private var mProjectsWithNull: MutableList<Project?> = ArrayList()

    @BeforeEach
    fun setup() {
        mProjects.clear()
        var project = Project("Project 1", null)
        project.id = Uuid.new()
        mProjects.add(project)
        project = Project("Project 2", null)
        project.id = Uuid.new()
        mProjects.add(project)
        project = Project("Project 3", mProjects[0])
        project.id = Uuid.new()
        mProjects.add(project)
        mProjectsWithNull.clear()
        mProjectsWithNull.add(null)
        mProjectsWithNull.addAll(mProjects)
    }

    @Test
    fun list_contains_false() {
        Assertions.assertFalse(mProjects.contains(Project()))
    }

    @Test
    fun list_contains_null_false() {
        Assertions.assertFalse(mProjects.contains(null))
    }

    @Test
    fun list_contains_true() {
        val project = Project()
        project.id = Uuid.parse(mProjects[1]!!.id.toString())
        Assertions.assertTrue(mProjects.contains(project))
    }

    @Test
    fun list_with_null_contains_false() {
        Assertions.assertFalse(mProjectsWithNull.contains(Project()))
    }

    @Test
    fun list_with_null_contains_true() {
        val project = Project()
        project.id = Uuid.parse(mProjects[0]!!.id.toString())
        Assertions.assertTrue(mProjectsWithNull.contains(project))
    }

    @Test
    fun list_with_null_contains_null_true() {
        Assertions.assertTrue(mProjectsWithNull.contains(null))
    }
}
