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
        project1.id = 1
        val project2 = Project()
        project2.id = 2
        Assert.assertFalse(project1 == project2)
        Assert.assertFalse(project2 == project1)
    }

    @Test
    fun equals_true() {
        val project1 = Project()
        project1.id = 11
        val project2 = Project()
        project2.id = 11
        Assert.assertTrue(project1 == project2)
        Assert.assertTrue(project2 == project1)
    }

    @Test
    fun equals_with_self_true() {
        val project = Project()
        project.id = 1
        Assert.assertTrue(project == project)
    }

    private var mProjects: MutableList<Project?> = ArrayList()
    private var mProjectsWithNull: MutableList<Project?> = ArrayList()

    @Before
    fun setup() {
        mProjects.clear()
        var project = Project("Project 1", null)
        project.id = 1
        mProjects.add(project)
        project = Project("Project 2", null)
        project.id = 2
        mProjects.add(project)
        project = Project("Project 3", mProjects[0])
        project.id = 3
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
        project.id = 2
        Assert.assertTrue(mProjects.contains(project))
    }

    @Test
    fun list_with_null_contains_false() {
        Assert.assertFalse(mProjectsWithNull.contains(Project()))
    }

    @Test
    fun list_with_null_contains_true() {
        val project = Project()
        project.id = 2
        Assert.assertTrue(mProjectsWithNull.contains(project))
    }

    @Test
    fun list_with_null_contains_null_true() {
        Assert.assertTrue(mProjectsWithNull.contains(null))
    }
}