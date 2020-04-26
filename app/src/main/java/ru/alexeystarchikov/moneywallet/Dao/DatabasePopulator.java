package ru.alexeystarchikov.moneywallet.Dao;

import android.content.Context;
import android.database.Cursor;

import androidx.sqlite.db.SupportSQLiteDatabase;

import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.R;

class DatabasePopulator {
    void populate(Context context, SupportSQLiteDatabase db) {
        populateCurrencies(context, db);
        populateAccounts(context, db);
    }

    private void populateCurrencies(Context context, SupportSQLiteDatabase db) {
        Cursor cursor = db.query("SELECT COUNT(*) FROM Currency");
        if (cursor == null)
            return;
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {

        }
        cursor.close();
    }

    private void populateAccounts(Context context, SupportSQLiteDatabase db) {
        Cursor cursor = db.query("SELECT COUNT(*) FROM Account");
        if (cursor == null)
            return;
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
            int currencyId = getMainCurrency(db);
            insertAccount(db, context.getString(R.string.db_account_cash), AccountType.Cash, currencyId);
            insertAccount(db, context.getString(R.string.db_account_creditcard), AccountType.CreditCard, currencyId);
            insertAccount(db, context.getString(R.string.db_account_bankaccount), AccountType.BankAccount, currencyId);
        }
        cursor.close();
    }

    private int getMainCurrency(SupportSQLiteDatabase db) {
        Cursor cursor = db.query("SELECT CurrencyID FROM Currency WHERE IsMain=1");
        if (cursor == null)
            return -1;
        int id = -1;
        if (cursor.moveToNext()) {
            id = cursor.getInt(0);
        } else {
            cursor.close();
            db.execSQL("INSERT INTO Currency (Name, ISOCode, Suffix, IsPrefix, Digits, IsMain) VALUES ('US dollar', 'USD', '$', 1, 2, 1)");
            cursor = db.query("SELECT CurrencyID FROM Currency WHERE IsMain=1");
            if (cursor.moveToNext()) {
                id = cursor.getInt(0);
            }
        }
        cursor.close();
        return id;
    }

    private void insertAccount(SupportSQLiteDatabase db, String name, AccountType type, int currencyId) {
        db.execSQL(
                "INSERT INTO Account (Name, Type, CurrencyCurrencyID) VALUES (?,?,?)",
                new Object[]{name, type, currencyId}
        );
    }
}
