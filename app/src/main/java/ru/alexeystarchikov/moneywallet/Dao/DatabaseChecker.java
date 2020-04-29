package ru.alexeystarchikov.moneywallet.Dao;

import android.content.Context;
import android.database.Cursor;

import androidx.sqlite.db.SupportSQLiteDatabase;

class DatabaseChecker {
    void check(Context context, SupportSQLiteDatabase db) {
        checkCategoriesFullName(db);
        checkProjectsFullName(db);
    }

    private void checkCategoriesFullName(SupportSQLiteDatabase db) {
        String sql = "WITH RECURSIVE\n" +
                "category_tree(Id, Name, FullName_calculated, FullName, Level) AS (\n" +
                "SELECT Category.CategoryID, Category.Name, Category.Name, Category.Name, 0 from Category WHERE ParentCategoryCategoryID is null\n" +
                "    UNION ALL\n" +
                "    SELECT Category.CategoryID, Category.Name, category_tree.FullName_calculated || \":\" || Category.Name, Category.FullName, category_tree.level+1\n" +
                "      FROM Category JOIN category_tree ON Category.ParentCategoryCategoryID=category_tree.id WHERE LEVEL<99\n" +
                ")\n" +
                "select Id, FullName_calculated from category_tree where FullName_calculated!=FullName";
        Cursor cursor = db.query(sql);
        while (cursor.moveToNext()) {
            db.execSQL("UPDATE Category SET FullName=? WHERE CategoryId=?", new Object[]{cursor.getString(1), cursor.getInt(0)});
        }
        cursor.close();
    }

    private void checkProjectsFullName(SupportSQLiteDatabase db) {

    }
}
