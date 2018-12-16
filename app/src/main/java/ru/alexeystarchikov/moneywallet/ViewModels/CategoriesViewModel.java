package ru.alexeystarchikov.moneywallet.ViewModels;

import java.util.List;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;

public class CategoriesViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;
    private LiveData<List<Category>> mCategories;

    @Inject
    public CategoriesViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
        mCategories = mDatabase.getCategoryDao().getAll();
    }

    public LiveData<List<Category>> categories() {
        return mCategories;
    }

    public void add(String name) {
        mDatabase.getCategoryDao().add(new Category(name));
    }

    public void delete(Category category) {
        //Удаляем категорию из базы
        mDatabase.getCategoryDao().delete(category);
    }
}
