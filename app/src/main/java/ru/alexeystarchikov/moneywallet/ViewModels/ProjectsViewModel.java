package ru.alexeystarchikov.moneywallet.ViewModels;

import java.util.List;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;

public class ProjectsViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;
    private LiveData<List<Project>> mProjects;

    @Inject
    public ProjectsViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
        mProjects = mDatabase.getProjectDao().getAll();
    }

    public LiveData<List<Project>> projects() {
        return mProjects;
    }

    public void add(String name) {
        mDatabase.getProjectDao().add(new Project(name));
    }

    public void delete(Project project) {
        //Удаляем проект из базы
        mDatabase.getProjectDao().delete(project);
    }
}
