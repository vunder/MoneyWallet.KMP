package ru.alexeystarchikov.moneywallet.models

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.util.*

class ProjectUnitTest {
    @Test
    fun equals_with_null_false() {
        val project = Project()
        Assert.assertFalse(project.equals(null))
    }

    @Test
    fun equals_false() {
        val project1 = Project()
        project1.id = UUID.randomUUID()
        val project2 = Project()
        project2.id = UUID.randomUUID()
        Assert.assertFalse(project1 == project2)
        Assert.assertFalse(project2 == project1)
    }

    @Test
    fun equals_true() {
        val project1 = Project()
        val id = UUID.randomUUID()
        project1.id = UUID.fromString(id.toString())
        val project2 = Project()
        project2.id = UUID.fromString(id.toString())
        Assert.assertTrue(project1 == project2)
        Assert.assertTrue(project2 == project1)
    }

    @Test
    fun equals_with_self_true() {
        val project = Project()
        project.id = UUID.randomUUID()
        Assert.assertTrue(project == project)
    }

    private var mProjects: MutableList<Project?> = ArrayList()
    private var mProjectsWithNull: MutableList<Project?> = ArrayList()

    @Before
    fun setup() {
        mProjects.clear()
        var project = Project("Project 1", null)
        project.id = UUID.randomUUID()
        mProjects.add(project)
        project = Project("Project 2", null)
        project.id = UUID.randomUUID()
        mProjects.add(project)
        project = Project("Project 3", mProjects[0])
        project.id = UUID.randomUUID()
        mProjects.add(project)
        mProjectsWithNull.clear()
        mProjectsWithNull.add(null)
        mProjectsWithNull.addAll(mProjects)
    }

    @Test
    fun list_contains_false() {
        Assert.assertFalse(mProjects.contains(Project()))
    }

    @Test
    fun list_contains_null_false() {
        Assert.assertFalse(mProjects.contains(null))
    }

    @Test
    fun list_contains_true() {
        val project = Project()
        project.id = UUID.fromString(mProjects[1]!!.id.toString())
        Assert.assertTrue(mProjects.contains(project))
    }

    @Test
    fun list_with_null_contains_false() {
        Assert.assertFalse(mProjectsWithNull.contains(Project()))
    }

    @Test
    fun list_with_null_contains_true() {
        val project = Project()
        project.id = UUID.fromString(mProjects[0]!!.id.toString())
        Assert.assertTrue(mProjectsWithNull.contains(project))
    }

    @Test
    fun list_with_null_contains_null_true() {
        Assert.assertTrue(mProjectsWithNull.contains(null))
    }
}
