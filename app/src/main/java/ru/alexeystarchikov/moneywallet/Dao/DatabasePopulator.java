package ru.alexeystarchikov.moneywallet.Dao;

import android.content.Context;
import android.database.Cursor;

import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.AccountTypeTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.R;

class DatabasePopulator {
    void populate(Context context, SupportSQLiteDatabase db) {
        populateCurrencies(db);
        populateCategories(context, db);
        populateAccounts(context, db);
    }

    private void populateCurrencies(SupportSQLiteDatabase db) {
        Cursor cursor = db.query("SELECT COUNT(*) FROM Currency");
        if (cursor == null)
            return;
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
            Date date;
            switch (Locale.getDefault().getCountry().toLowerCase()) {
                case "us":
                    int mainId = insertCurrency(db, "US Dollar", "$", 2, "USD", true, true);
                    int c1 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    int c2 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 1.196, c1);
                    insertCurrencyRate(db, date, 1.358, c2);
                    break;
                case "ru":
                    mainId = insertCurrency(db, "Российский рубль", "₽", 2, "RUB", false, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    int c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 57.65, c1);
                    insertCurrencyRate(db, date, 68.96, c2);
                    insertCurrencyRate(db, date, 78.16, c3);
                    break;
                case "gb":
                    mainId = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 0.7362, c1);
                    insertCurrencyRate(db, date, 0.8808, c2);
                    break;
                case "ua":
                    mainId = insertCurrency(db, "Українська гривня", "₴", 2, "UAH", false, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 26.22, c1);
                    insertCurrencyRate(db, date, 31.36, c2);
                    insertCurrencyRate(db, date, 35.55, c3);
                    break;
                case "by":
                    mainId = insertCurrency(db, "Беларускі рубе́ль", "Br", 2, "BYR", false, true);
                    c1 = insertCurrency(db, "Российский рубль", "₽", 2, "RUB", false, false);
                    c2 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c3 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    int c4 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 0.03407, c1);
                    insertCurrencyRate(db, date, 1.96, c2);
                    insertCurrencyRate(db, date, 2.345, c3);
                    insertCurrencyRate(db, date, 2.662, c4);
                    break;
                case "kg":
                    mainId = insertCurrency(db, "Киргизский сом", "сом", 2, "KGS", false, true);
                    c1 = insertCurrency(db, "Российский рубль", "₽", 2, "RUB", false, false);
                    c2 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    c4 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 1.19, c1);
                    insertCurrencyRate(db, date, 68.48, c2);
                    insertCurrencyRate(db, date, 81.93, c3);
                    insertCurrencyRate(db, date, 93.02, c4);
                    break;
                case "uz":
                    mainId = insertCurrency(db, "Узбекский сум", "сўм", 2, "UZS", false, true);
                    c1 = insertCurrency(db, "Российский рубль", "₽", 2, "RUB", false, false);
                    c2 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c3 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c4 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 139d, c1);
                    insertCurrencyRate(db, date, 8012d, c2);
                    insertCurrencyRate(db, date, 9583d, c3);
                    insertCurrencyRate(db, date, 10860d, c4);
                    break;
                case "br":
                    mainId = insertCurrency(db, "Brazilian real", "сўм", 2, "BRL", true, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 21).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 3.128, c1);
                    insertCurrencyRate(db, date, 3.723, c2);
                    insertCurrencyRate(db, date, 4.216, c3);
                    break;
                case "za":
                    mainId = insertCurrency(db, "South African Rand", "R", 2, "ZAR", true, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 21).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 13.14, c1);
                    insertCurrencyRate(db, date, 15.72, c2);
                    insertCurrencyRate(db, date, 17.85, c3);
                    break;
                case "ro":
                    mainId = insertCurrency(db, "Romanian leu", "lei", 2, "RON", false, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 4.06, c1);
                    insertCurrencyRate(db, date, 4.857, c2);
                    insertCurrencyRate(db, date, 5.515, c3);
                    break;
                case "md":
                    mainId = insertCurrency(db, "Leu moldovenesc", "L", 2, "MDL", false, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 18.03, c1);
                    insertCurrencyRate(db, date, 21.56, c2);
                    insertCurrencyRate(db, date, 24.44, c3);
                    break;
                case "bg":
                    mainId = insertCurrency(db, "Bulgarian lev", "лв", 2, "BGN", false, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 20).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 1.629, c1);
                    insertCurrencyRate(db, date, 1.956, c2);
                    insertCurrencyRate(db, date, 2.204, c3);
                    break;
                case "ca":
                    mainId = insertCurrency(db, "Canadian dollar", "лв", 2, "CAD", true, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 20).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 1.223, c1);
                    insertCurrencyRate(db, date, 1.468, c2);
                    insertCurrencyRate(db, date, 1.655, c3);
                    break;
                case "th":
                    mainId = insertCurrency(db, "บาท", "лв", 2, "THB", true, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 33.07, c1);
                    insertCurrencyRate(db, date, 39.56, c2);
                    insertCurrencyRate(db, date, 44.91, c3);
                    break;
                case "pl":
                    mainId = insertCurrency(db, "Polish złoty", "zł", 2, "PLN", false, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 3.586, c1);
                    insertCurrencyRate(db, date, 4.29, c2);
                    insertCurrencyRate(db, date, 4.871, c3);
                    break;
                case "in":
                    mainId = insertCurrency(db, "Indian rupee", "₹", 2, "INR", true, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 64.08, c1);
                    insertCurrencyRate(db, date, 76.66, c2);
                    insertCurrencyRate(db, date, 87.03, c3);
                    break;
                case "cz":
                    mainId = insertCurrency(db, "Koruna Česká", "Kč", 2, "CZK", false, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 21.79, c1);
                    insertCurrencyRate(db, date, 26.07, c2);
                    insertCurrencyRate(db, date, 29.6, c3);
                    break;
                case "tr":
                    mainId = insertCurrency(db, "Türk lirası", "₺", 2, "TRY", true, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Euro", "€", 2, "EUR", true, false);
                    c3 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 15).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 3.553, c1);
                    insertCurrencyRate(db, date, 4.25, c2);
                    insertCurrencyRate(db, date, 4.825, c3);
                    break;
                default:
                    mainId = insertCurrency(db, "Euro", "€", 2, "EUR", true, true);
                    c1 = insertCurrency(db, "US Dollar", "$", 2, "USD", true, false);
                    c2 = insertCurrency(db, "Pound sterling", "£", 2, "GBP", true, false);
                    date = new GregorianCalendar(2017, Calendar.SEPTEMBER, 22).getTime();
                    insertCurrencyRate(db, date, 1d, mainId);
                    insertCurrencyRate(db, date, 0.8361, c1);
                    insertCurrencyRate(db, date, 1.133, c2);
                    break;
            }
        }
        cursor.close();
        //Recreate main currency if needed
        getMainCurrency(db);
    }

    private void populateCategories(Context context, SupportSQLiteDatabase db) {
        Cursor cursor = db.query("SELECT COUNT(*) FROM Category");
        if (cursor == null)
            return;
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
            String parentName = context.getString(R.string.db_category1_salary);
            int c1 = insertCategory(db, parentName, true);
            insertCategory(db, context.getString(R.string.db_category1_sub1_basic), parentName, true, c1);
            insertCategory(db, context.getString(R.string.db_category1_sub2_bonus), parentName, true, c1);
            insertCategory(db, context.getString(R.string.db_category1_sub3_overtime), parentName, true, c1);

            parentName = context.getString(R.string.db_category2_automobile);
            int c2 = insertCategory(db, parentName, false);
            insertCategory(db, context.getString(R.string.db_category2_sub1_gasoline), parentName, false, c2);
            insertCategory(db, context.getString(R.string.db_category2_sub2_repair), parentName, false, c2);
            insertCategory(db, context.getString(R.string.db_category2_sub3_service), parentName, false, c2);

            parentName = context.getString(R.string.db_category3_food);
            int c3 = insertCategory(db, parentName, false);
            insertCategory(db, context.getString(R.string.db_category3_sub1_products), parentName, false, c3);
            insertCategory(db, context.getString(R.string.db_category3_sub2_lunch), parentName, false, c3);
            insertCategory(db, context.getString(R.string.db_category3_sub3_restaurant), parentName, false, c3);

            parentName = context.getString(R.string.db_category4_bills);
            int c4 = insertCategory(db, parentName, false);
            insertCategory(db, context.getString(R.string.db_category4_sub1_internet), parentName, false, c4);
            insertCategory(db, context.getString(R.string.db_category4_sub2_phone), parentName, false, c4);
            insertCategory(db, context.getString(R.string.db_category4_sub3_electricity), parentName, false, c4);
            insertCategory(db, context.getString(R.string.db_category4_sub4_rent), parentName, false, c4);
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

    private int insertCategory(SupportSQLiteDatabase db, String name, boolean income) {
        db.execSQL(
                "INSERT INTO Category (Name, FullName, IsIncome) VALUES (?,?,?)",
                new Object[]{name, name, income}
        );
        try (Cursor cursor = db.query("SELECT CategoryID FROM Category ORDER BY CategoryID DESC LIMIT 1")) {
            return cursor.moveToNext() ? cursor.getInt(0) : -1;
        }
    }

    private void insertCategory(SupportSQLiteDatabase db, String name, String parentFullName, boolean income, Integer parentId) {
        db.execSQL(
                "INSERT INTO Category (Name, FullName, IsIncome, ParentCategoryCategoryID) VALUES (?,?,?,?)",
                new Object[]{name, parentFullName + ":" + name, income, parentId}
        );
    }

    private int insertCurrency(SupportSQLiteDatabase db, String name, String suffix, int digits, String isoCode, boolean prefix, boolean main) {
        db.execSQL(
                "INSERT INTO Currency (Name, ISOCode, Suffix, IsPrefix, Digits, IsMain) VALUES (?,?,?,?,?,?)",
                new Object[]{name, isoCode, suffix, prefix, digits, main}
        );
        try (Cursor cursor = db.query("SELECT CurrencyID FROM Currency ORDER BY CurrencyID DESC LIMIT 1")) {
            return cursor.moveToNext() ? cursor.getInt(0) : -1;
        }
    }

    private void insertCurrencyRate(SupportSQLiteDatabase db, Date date, double rate, int currencyId) {
        db.execSQL(
                "INSERT INTO CurrencyRate (ParentCurrencyCurrencyID, Date, Rate) VALUES (?,?,?)",
                new Object[]{currencyId, DateTypeConverter.toString(date), rate}
        );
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
                cursor.close();
                cursor = db.query("SELECT COUNT(*) FROM CurrencyRate ParentCurrencyCurrencyID=?", new Object[]{id});
                if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
                    insertCurrencyRate(db, new Date(), 1d, id);
                }
            }
        }
        cursor.close();
        return id;
    }

    private void insertAccount(SupportSQLiteDatabase db, String name, AccountType type, int currencyId) {
        db.execSQL(
                "INSERT INTO Account (Name, Type, IsOpen, ConsiderBalance, CurrencyCurrencyID) VALUES (?,?,1,1,?)",
                new Object[]{name, AccountTypeTypeConverter.toInt(type), currencyId}
        );
    }
}
