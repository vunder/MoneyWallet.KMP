package ru.alexeystarchikov.moneywallet.ViewModels;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class CategoriesViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;
    private LiveData<List<Category>> mCategoriesTree;
    private LiveData<List<Category>> mCategories;

    @Inject
    CategoriesViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
        mCategories = mDatabase.getCategoryDao().getAll();
        mCategoriesTree = Transformations.map(mCategories, list -> {
            List<Category> categories = new ArrayList<>(list.size());
            int i = 0;
            while (i < list.size()) {
                Category category = list.get(i);
                if (category.getParentId() == null) {
                    list.remove(category);
                    fillCategories(list, categories, category, 0);
                } else {
                    ++i;
                }
            }
            return categories;
        });
    }

    private void fillCategories(List<Category> source, List<Category> dest, Category parent, int level) {
        char[] prefix = new char[5 * level];
        Arrays.fill(prefix, ' ');
        Category newCategory = new Category(new String(prefix) + parent.getName(), parent.isIncome());
        newCategory.setId(parent.getId());
        newCategory.setParentId(parent.getParentId());
        newCategory.setFullName(parent.getFullName());
        dest.add(newCategory);
        int i = 0;
        while (i < source.size()) {
            Category category = source.get(i);
            if (!IntegerUtils.valueChanged(category.getParentId(), parent.getId())) {
                source.remove(category);
                fillCategories(source, dest, category, level + 1);
            } else {
                ++i;
            }
        }
    }

    public LiveData<List<Category>> categoriesTree() {
        return mCategoriesTree;
    }

    public LiveData<List<Category>> categories() {
        return mCategories;
    }

//    public void add(String name) {
//        mDatabase.getCategoryDao().add(new Category(name));
//    }

    public void update(Category category) {
        Category sourceCategory = mDatabase.getCategoryDao().get(category.getId());
        mDatabase.getCategoryDao().update(category);
        if (StringUtils.textChanged(sourceCategory.getName(), category.getName())) {
            Category parentCategory = category.getParentId() != null
                    ? mDatabase.getCategoryDao().get(category.getParentId())
                    : null;
            updateFullNameOnDelete(category, parentCategory);
        }
    }

    public void delete(Category category) {
        category = mDatabase.getCategoryDao().get(category.getId());
        Category parent = category.getParentId() != null
                ? mDatabase.getCategoryDao().get(category.getParentId())
                : null;
        updateFullNameOnDelete(category, parent);
        //Удаляем категорию из базы
        mDatabase.getCategoryDao().delete(category);
    }

    private void updateFullNameOnDelete(Category category, Category parentCategory) {
        for (Category subCategory : mDatabase.getCategoryDao().getSubcategories(category.getId())) {
            String prefix = parentCategory != null
                    ? parentCategory.getFullName() + ":"
                    : category.getFullName() + ":";
            subCategory.setFullName(prefix + subCategory.getName());
            mDatabase.getCategoryDao().update(subCategory);
            updateFullNameOnDelete(subCategory, subCategory);
        }
    }
}
