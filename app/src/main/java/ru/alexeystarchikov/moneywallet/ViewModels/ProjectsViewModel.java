package ru.alexeystarchikov.moneywallet.ViewModels;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.models.Project;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class ProjectsViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;
    private LiveData<List<Project>> mProjectsTree;
    private LiveData<List<Project>> mProjects;

    @Inject
    ProjectsViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
        mProjects = mDatabase.getProjectDao().getAll();
        mProjectsTree = Transformations.map(mProjects, list -> {
            List<Project> projects = new ArrayList<>(list.size());
            int i = 0;
            while (i < list.size()) {
                Project project = list.get(i);
                if (project.getParentId() == null) {
                    list.remove(project);
                    fillProjects(list, projects, project, 0);
                } else {
                    ++i;
                }
            }
            return projects;
        });
    }

    private void fillProjects(List<Project> source, List<Project> dest, Project parent, int level) {
        char[] prefix = new char[5 * level];
        Arrays.fill(prefix, ' ');
        Project newProject = new Project(new String(prefix) + parent.getName());
        newProject.setId(parent.getId());
        newProject.setParentId(parent.getParentId());
        dest.add(newProject);
        int i = 0;
        while (i < source.size()) {
            Project project = source.get(i);
            if (!IntegerUtils.valueChanged(project.getParentId(), parent.getId())) {
                source.remove(project);
                fillProjects(source, dest, project, level + 1);
            } else {
                ++i;
            }
        }
    }

    public LiveData<List<Project>> projectsTree() {
        return mProjectsTree;
    }

    public LiveData<List<Project>> projects() {
        return mProjects;
    }

    public void add(String name) {
        mDatabase.getProjectDao().add(new Project(name));
    }

    public void update(Project project) {
        Project sourceProject = mDatabase.getProjectDao().get(project.getId());
        mDatabase.getProjectDao().update(project);
        if (StringUtils.textChanged(sourceProject.getName(), project.getName())) {
            Project parentProject = project.getParentId() != null
                    ? mDatabase.getProjectDao().get(project.getParentId())
                    : null;
            updateFullNameOnDelete(project, parentProject);
        }
    }

    public void delete(Project project) {
        project = mDatabase.getProjectDao().get(project.getId());
        if (project != null) {
            Project parent = project.getParentId() != null
                    ? mDatabase.getProjectDao().get(project.getParentId())
                    : null;
            updateFullNameOnDelete(project, parent);
            //Удаляем проект из базы
            mDatabase.getProjectDao().delete(project);
        }
    }

    private void updateFullNameOnDelete(Project project, Project parentProject) {
        for (Project subProject : mDatabase.getProjectDao().getSubProjects(project.getId())) {
            String prefix = parentProject != null
                    ? parentProject.getFullName() + ":"
                    : project.getFullName() + ":";
            subProject.setFullName(prefix + subProject.getName());
            mDatabase.getProjectDao().update(subProject);
            updateFullNameOnDelete(subProject, subProject);
        }
    }
}
