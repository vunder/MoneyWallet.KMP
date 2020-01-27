package ru.alexeystarchikov.moneywallet.helpers;

import ru.alexeystarchikov.moneywallet.Models.Project;

public final class CategoryHelper {
    public static String getFullName(Category category, List<Category> categories) {
        StringBuilder builder = new StringBuilder(100);
        while (category != null) {
            builder.insert(0, category.getName());
            if (category.getParentId() != null) {
                builder.insert(0, ":");
                for (int i = 0; i < categories.size(); ++i) {
                    if (categories.get(i).getId() == category.getParentId()) {
                        category = categories.get(i);
                        break;
                    }
                }
            }
        }
        return builder.toString();
    }
}
