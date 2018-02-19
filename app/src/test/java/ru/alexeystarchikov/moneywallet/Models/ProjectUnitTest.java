package ru.alexeystarchikov.moneywallet.Models;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class ProjectUnitTest {

    @Test
    public void equals_with_null_false() {
        Project project = new Project();
        Assert.assertFalse(project.equals(null));
    }

    @Test
    public void equals_false() {
        Project project1 = new Project();
        project1.setId(1);
        Project project2 = new Project();
        project2.setId(2);
        Assert.assertFalse(project1.equals(project2));
        Assert.assertFalse(project2.equals(project1));
    }

    @Test
    public void equals_true() {
        Project project1 = new Project();
        project1.setId(11);
        Project project2 = new Project();
        project2.setId(11);
        Assert.assertTrue(project1.equals(project2));
        Assert.assertTrue(project2.equals(project1));
    }

    @Test
    public void equals_with_self_true() {
        Project project = new Project();
        project.setId(1);
        Assert.assertTrue(project.equals(project));
    }

    private List<Project> mProjects;
    private List<Project> mProjectsWithNull;

    @Before
    public void Setup() {
        mProjects = new ArrayList<>();
        Project project = new Project("Project 1", null);
        project.setId(1);
        mProjects.add(project);
        project = new Project("Project 2", null);
        project.setId(2);
        mProjects.add(project);
        project = new Project("Project 3", mProjects.get(0));
        project.setId(3);
        mProjects.add(project);

        mProjectsWithNull = new ArrayList<>();
        mProjectsWithNull.add(null);
        mProjectsWithNull.addAll(mProjects);
    }

    @Test
    public void list_contains_false() {
        Assert.assertFalse(mProjects.contains(new Project()));
    }

    @Test
    public void list_contains_null_false() {
        Assert.assertFalse(mProjects.contains(null));
    }

    @Test
    public void list_contains_true() {
        Project project = new Project();
        project.setId(2);
        Assert.assertTrue(mProjects.contains(project));
    }

    @Test
    public void list_with_null_contains_false() {
        Assert.assertFalse(mProjectsWithNull.contains(new Project()));
    }

    @Test
    public void list_with_null_contains_true() {
        Project project = new Project();
        project.setId(2);
        Assert.assertTrue(mProjectsWithNull.contains(project));
    }

    @Test
    public void list_with_null_contains_null_true() {
        Assert.assertTrue(mProjectsWithNull.contains(null));
    }

}
