package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_1_2;
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_2_3;

public class DatabaseHelper {
    public static boolean checkDatabase(Context context, String databaseName) {
        boolean result;
        DbHelper helper = new DbHelper(context, databaseName, null, 3);
        SQLiteDatabase database = helper.getWritableDatabase();
        boolean hasVersion;
        try (Cursor cursor = database.rawQuery("select * from sqlite_master where name='room_master_table '", null)) {
            hasVersion = cursor.moveToNext();
        }
        if (!hasVersion) {
            SupportSQLiteDatabaseWrapper wrapper = new SupportSQLiteDatabaseWrapper(database);
            result = runMigration(Migration_1_2.MIGRATION, wrapper)
                    && runMigration(Migration_2_3.MIGRATION, wrapper);
        } else {
            result = true;
        }
        database.close();
        helper.close();

        if (result) {
            try {
                MoneyWalletDatabase db = MoneyWalletDatabase.createInstance(context, databaseName);
                SupportSQLiteDatabase d = db.getOpenHelper().getWritableDatabase();
                try (Cursor cursor = d.query("SELECT * FROM Account")) {
                    cursor.moveToNext();
                }
                db.close();
            } catch (Exception ignored) {
                result = false;
            }
        }

        return result;
    }

    static boolean runMigration(Migration migration, SupportSQLiteDatabase database) {
        boolean result;
        database.beginTransaction();
        try {
            migration.migrate(database);
            database.setTransactionSuccessful();
            result = true;
        } catch (Exception ignored) {
            result = false;
        }
        database.endTransaction();
        return result;
    }

    static class DbHelper extends SQLiteOpenHelper {
        public DbHelper(@Nullable Context context, @Nullable String name, @Nullable SQLiteDatabase.CursorFactory factory, int version) {
            super(context, name, factory, version);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {

        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        }
    }
}
