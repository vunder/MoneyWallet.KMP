package ru.alexeystarchikov.moneywallet.helpers;

import android.util.Log;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Category;

public final class CategoryHelper {
    private static final String TAG = CategoryHelper.class.getSimpleName();
    private static final int MAX_PARENT_LEVEL = 128;

    public static String getFullName(Category category, List<Category> categories) {
        StringBuilder builder = new StringBuilder(100);
        int level = 0;
        while (category != null) {
            builder.insert(0, category.getName());
            if (level > MAX_PARENT_LEVEL) {
                Log.e(TAG, "Reached maximum level for category id=" + category.getId() + " fullname=" + category.getFullName());
                break;
            }
            if (category.getParentId() != null) {
                builder.insert(0, ":");
                ++level;
                for (int i = 0; i < categories.size(); ++i) {
                    if (categories.get(i).getId() == category.getParentId()) {
                        category = categories.get(i);
                        break;
                    }
                }
            } else {
                category = null;
            }
        }
        return builder.toString();
    }
}
