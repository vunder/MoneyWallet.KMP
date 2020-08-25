package ru.alexeystarchikov.moneywallet.Dao

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.util.*

internal class DatabasePopulator {
    fun populate(context: Context, db: SupportSQLiteDatabase) {
        populateCurrencies(db)
        populateCategories(context, db)
        populateAccounts(context, db)
    }

    private fun populateCurrencies(db: SupportSQLiteDatabase) {
        val cursor = db.query("SELECT COUNT(*) FROM Currency") ?: return
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
            val date: Date
            when (Locale.getDefault().country.toLowerCase(Locale.getDefault())) {
                "us" -> {
                    val mainId = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = true)
                    val c1 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 1.196, c1)
                    insertCurrencyRate(db, date, 1.358, c2)
                }
                "ru" -> {
                    val mainId = insertCurrency(db, "Российский рубль", "₽", "RUB", prefix = false, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 22).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 57.65, c1)
                    insertCurrencyRate(db, date, 68.96, c2)
                    insertCurrencyRate(db, date, 78.16, c3)
                }
                "gb" -> {
                    val mainId = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 0.7362, c1)
                    insertCurrencyRate(db, date, 0.8808, c2)
                }
                "ua" -> {
                    val mainId = insertCurrency(db, "Українська гривня", "₴", "UAH", prefix = false, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 22).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 26.22, c1)
                    insertCurrencyRate(db, date, 31.36, c2)
                    insertCurrencyRate(db, date, 35.55, c3)
                }
                "by" -> {
                    val mainId = insertCurrency(db, "Беларускі рубе́ль", "Br", "BYR", prefix = false, main = true)
                    val c1 = insertCurrency(db, "Российский рубль", "₽", "RUB", prefix = false, main = false)
                    val c2 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c4 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 0.03407, c1)
                    insertCurrencyRate(db, date, 1.96, c2)
                    insertCurrencyRate(db, date, 2.345, c3)
                    insertCurrencyRate(db, date, 2.662, c4)
                }
                "kg" -> {
                    val mainId = insertCurrency(db, "Киргизский сом", "сом", "KGS", prefix = false, main = true)
                    val c1 = insertCurrency(db, "Российский рубль", "₽", "RUB", prefix = false, main = false)
                    val c2 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    val c4 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 1.19, c1)
                    insertCurrencyRate(db, date, 68.48, c2)
                    insertCurrencyRate(db, date, 81.93, c3)
                    insertCurrencyRate(db, date, 93.02, c4)
                }
                "uz" -> {
                    val mainId = insertCurrency(db, "Узбекский сум", "сўм", "UZS", prefix = false, main = true)
                    val c1 = insertCurrency(db, "Российский рубль", "₽", "RUB", prefix = false, main = false)
                    val c2 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c4 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 22).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 139.0, c1)
                    insertCurrencyRate(db, date, 8012.0, c2)
                    insertCurrencyRate(db, date, 9583.0, c3)
                    insertCurrencyRate(db, date, 10860.0, c4)
                }
                "br" -> {
                    val mainId = insertCurrency(db, "Brazilian real", "сўм", "BRL", prefix = true, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 21).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 3.128, c1)
                    insertCurrencyRate(db, date, 3.723, c2)
                    insertCurrencyRate(db, date, 4.216, c3)
                }
                "za" -> {
                    val mainId = insertCurrency(db, "South African Rand", "R", "ZAR", prefix = true, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 21).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 13.14, c1)
                    insertCurrencyRate(db, date, 15.72, c2)
                    insertCurrencyRate(db, date, 17.85, c3)
                }
                "ro" -> {
                    val mainId = insertCurrency(db, "Romanian leu", "lei", "RON", prefix = false, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 4.06, c1)
                    insertCurrencyRate(db, date, 4.857, c2)
                    insertCurrencyRate(db, date, 5.515, c3)
                }
                "md" -> {
                    val mainId = insertCurrency(db, "Leu moldovenesc", "L", "MDL", prefix = false, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 18.03, c1)
                    insertCurrencyRate(db, date, 21.56, c2)
                    insertCurrencyRate(db, date, 24.44, c3)
                }
                "bg" -> {
                    val mainId = insertCurrency(db, "Bulgarian lev", "лв", "BGN", prefix = false, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 20).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 1.629, c1)
                    insertCurrencyRate(db, date, 1.956, c2)
                    insertCurrencyRate(db, date, 2.204, c3)
                }
                "ca" -> {
                    val mainId = insertCurrency(db, "Canadian dollar", "лв", "CAD", prefix = true, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 20).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 1.223, c1)
                    insertCurrencyRate(db, date, 1.468, c2)
                    insertCurrencyRate(db, date, 1.655, c3)
                }
                "th" -> {
                    val mainId = insertCurrency(db, "บาท", "лв", "THB", prefix = true, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 33.07, c1)
                    insertCurrencyRate(db, date, 39.56, c2)
                    insertCurrencyRate(db, date, 44.91, c3)
                }
                "pl" -> {
                    val mainId = insertCurrency(db, "Polish złoty", "zł", "PLN", prefix = false, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 3.586, c1)
                    insertCurrencyRate(db, date, 4.29, c2)
                    insertCurrencyRate(db, date, 4.871, c3)
                }
                "in" -> {
                    val mainId = insertCurrency(db, "Indian rupee", "₹", "INR", prefix = true, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 64.08, c1)
                    insertCurrencyRate(db, date, 76.66, c2)
                    insertCurrencyRate(db, date, 87.03, c3)
                }
                "cz" -> {
                    val mainId = insertCurrency(db, "Koruna Česká", "Kč", "CZK", prefix = false, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 21.79, c1)
                    insertCurrencyRate(db, date, 26.07, c2)
                    insertCurrencyRate(db, date, 29.6, c3)
                }
                "tr" -> {
                    val mainId = insertCurrency(db, "Türk lirası", "₺", "TRY", prefix = true, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 15).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 3.553, c1)
                    insertCurrencyRate(db, date, 4.25, c2)
                    insertCurrencyRate(db, date, 4.825, c3)
                }
                else -> {
                    val mainId = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = true)
                    val c1 = insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = false)
                    date = GregorianCalendar(2017, Calendar.SEPTEMBER, 22).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 0.8361, c1)
                    insertCurrencyRate(db, date, 1.133, c2)
                }
            }
        }
        cursor.close()
        //Recreate main currency if needed
        getMainCurrency(db)
    }

    private fun populateCategories(context: Context, db: SupportSQLiteDatabase) {
        val cursor = db.query("SELECT COUNT(*) FROM Category") ?: return
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
            var parentName = context.getString(R.string.db_category1_salary)
            val c1 = insertCategory(db, parentName, true)
            insertCategory(db, context.getString(R.string.db_category1_sub1_basic), parentName, true, c1)
            insertCategory(db, context.getString(R.string.db_category1_sub2_bonus), parentName, true, c1)
            insertCategory(db, context.getString(R.string.db_category1_sub3_overtime), parentName, true, c1)
            parentName = context.getString(R.string.db_category2_automobile)
            val c2 = insertCategory(db, parentName, false)
            insertCategory(db, context.getString(R.string.db_category2_sub1_gasoline), parentName, false, c2)
            insertCategory(db, context.getString(R.string.db_category2_sub2_repair), parentName, false, c2)
            insertCategory(db, context.getString(R.string.db_category2_sub3_service), parentName, false, c2)
            parentName = context.getString(R.string.db_category3_food)
            val c3 = insertCategory(db, parentName, false)
            insertCategory(db, context.getString(R.string.db_category3_sub1_products), parentName, false, c3)
            insertCategory(db, context.getString(R.string.db_category3_sub2_lunch), parentName, false, c3)
            insertCategory(db, context.getString(R.string.db_category3_sub3_restaurant), parentName, false, c3)
            parentName = context.getString(R.string.db_category4_bills)
            val c4 = insertCategory(db, parentName, false)
            insertCategory(db, context.getString(R.string.db_category4_sub1_internet), parentName, false, c4)
            insertCategory(db, context.getString(R.string.db_category4_sub2_phone), parentName, false, c4)
            insertCategory(db, context.getString(R.string.db_category4_sub3_electricity), parentName, false, c4)
            insertCategory(db, context.getString(R.string.db_category4_sub4_rent), parentName, false, c4)
        }
        cursor.close()
    }

    private fun populateAccounts(context: Context, db: SupportSQLiteDatabase) {
        val cursor = db.query("SELECT COUNT(*) FROM Account") ?: return
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
            val currencyId = getMainCurrency(db)
            insertAccount(db, context.getString(R.string.db_account_cash), AccountType.Cash, currencyId)
            insertAccount(db, context.getString(R.string.db_account_creditcard), AccountType.CreditCard, currencyId)
            insertAccount(db, context.getString(R.string.db_account_bankaccount), AccountType.BankAccount, currencyId)
        }
        cursor.close()
    }

    private fun insertCategory(db: SupportSQLiteDatabase, name: String, income: Boolean): Int {
        db.execSQL(
                "INSERT INTO Category (Name, FullName, IsIncome, SyncId) VALUES (?,?,?,?)", arrayOf(name, name, income,UUID.randomUUID().toString()))
        db.query("SELECT CategoryID FROM Category ORDER BY CategoryID DESC LIMIT 1").use { cursor -> return if (cursor.moveToNext()) cursor.getInt(0) else -1 }
    }

    private fun insertCategory(db: SupportSQLiteDatabase, name: String, parentFullName: String, income: Boolean, parentId: Int) {
        db.execSQL(
                "INSERT INTO Category (Name, FullName, IsIncome, ParentCategoryCategoryID, SyncId) VALUES (?,?,?,?,?)", arrayOf(name, "$parentFullName:$name", income, parentId, UUID.randomUUID().toString()))
    }

    private fun insertCurrency(db: SupportSQLiteDatabase, name: String, suffix: String, isoCode: String, prefix: Boolean, main: Boolean): Int {
        db.execSQL(
                "INSERT INTO Currency (Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES (?,?,?,?,?,?,?)", arrayOf(name, isoCode, suffix, prefix, 2, main, UUID.randomUUID().toString()))
        db.query("SELECT CurrencyID FROM Currency ORDER BY CurrencyID DESC LIMIT 1").use { cursor -> return if (cursor.moveToNext()) cursor.getInt(0) else -1 }
    }

    private fun insertCurrencyRate(db: SupportSQLiteDatabase, date: Date, rate: Double, currencyId: Int) {
        db.execSQL(
                "INSERT INTO CurrencyRate (ParentCurrencyCurrencyID, Date, Rate, SyncId) VALUES (?,?,?,?)", arrayOf(currencyId, DateTypeConverter.toString(date), rate, UUID.randomUUID().toString()))
    }

    private fun getMainCurrency(db: SupportSQLiteDatabase): Int {
        var id = -1
        db.query("SELECT CurrencyID FROM Currency WHERE IsMain=1").use { cursor ->
            if (cursor.moveToNext())
                id = cursor.getInt(0)

        }
        if (id <= 0) {
            db.execSQL("INSERT INTO Currency (Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES ('US dollar', 'USD', '$', 1, 2, 1, ${UUID.randomUUID()})")
            db.query("SELECT CurrencyID FROM Currency WHERE IsMain=1").use { cursor ->
                if (cursor.moveToNext())
                    id = cursor.getInt(0)
            }
            if (id > 0) {
                db.query("SELECT COUNT(*) FROM CurrencyRate ParentCurrencyCurrencyID=?", arrayOf<Any>(id)).use { cursor ->
                    if (cursor.moveToNext() && cursor.getInt(0) <= 0)
                        insertCurrencyRate(db, Date(), 1.0, id)

                }
            }
        }
        return id
    }

    private fun insertAccount(db: SupportSQLiteDatabase, name: String, type: AccountType, currencyId: Int) {
        db.execSQL(
                "INSERT INTO Account (Name, Type, IsOpen, ConsiderBalance, CurrencyCurrencyID, SyncId) VALUES (?,?,1,1,?,?)", arrayOf(name, AccountTypeTypeConverter.toInt(type), currencyId, UUID.randomUUID().toString()))
    }
}