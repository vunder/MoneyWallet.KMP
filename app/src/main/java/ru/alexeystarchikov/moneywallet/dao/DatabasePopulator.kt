package ru.alexeystarchikov.moneywallet.dao

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import java.util.*

internal class DatabasePopulator {
    fun populate(context: Context, db: SupportSQLiteDatabase) {
        populateCurrencies(db)
        populateCategories(context, db)
        populateAccounts(context, db)
    }

    private val uuidConverter = UUIDTypeConverter()

    private fun newUUID() = uuidConverter.fromUUID(UUID.randomUUID())

    private fun populateCurrencies(db: SupportSQLiteDatabase) {
        val noCurrency = db.query("SELECT COUNT(*) FROM Currency").use { cursor ->
            return@use cursor.moveToNext() && cursor.getInt(0) <= 0
        }
        if (noCurrency) {
            when (Locale.getDefault().country.lowercase(Locale.getDefault())) {
                "us" -> {
                    val mainId =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = true)
                    val c1 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c2 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 1.17, c1)
                    insertCurrencyRate(db, date, 1.298, c2)
                }
                "ru" -> {
                    val mainId = insertCurrency(
                        db,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 79.33, c1)
                    insertCurrencyRate(db, date, 92.8, c2)
                    insertCurrencyRate(db, date, 103.0, c3)
                }
                "gb" -> {
                    val mainId =
                        insertCurrency(db, "Pound sterling", "£", "GBP", prefix = true, main = true)
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 0.7702, c1)
                    insertCurrencyRate(db, date, 0.901, c2)
                }
                "ua" -> {
                    val mainId = insertCurrency(
                        db,
                        "Українська гривня",
                        "₴",
                        "UAH",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 29.13, c1)
                    insertCurrencyRate(db, date, 34.07, c2)
                    insertCurrencyRate(db, date, 37.82, c3)
                }
                "by" -> {
                    val mainId = insertCurrency(
                        db,
                        "Беларускі рубе́ль",
                        "Br",
                        "BYR",
                        prefix = false,
                        main = true
                    )
                    val c1 = insertCurrency(
                        db,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = false
                    )
                    val c2 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c4 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 0.03304, c1)
                    insertCurrencyRate(db, date, 2.622, c2)
                    insertCurrencyRate(db, date, 3.067, c3)
                    insertCurrencyRate(db, date, 3.404, c4)
                }
                "kg" -> {
                    val mainId = insertCurrency(
                        db,
                        "Киргизский сом",
                        "сом",
                        "KGS",
                        prefix = false,
                        main = true
                    )
                    val c1 = insertCurrency(
                        db,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = false
                    )
                    val c2 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val c4 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 1.033, c1)
                    insertCurrencyRate(db, date, 81.92, c2)
                    insertCurrencyRate(db, date, 95.83, c3)
                    insertCurrencyRate(db, date, 106.4, c4)
                }
                "uz" -> {
                    val mainId = insertCurrency(
                        db,
                        "Узбекский сум",
                        "сўм",
                        "UZS",
                        prefix = false,
                        main = true
                    )
                    val c1 = insertCurrency(
                        db,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = false
                    )
                    val c2 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c4 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 130.4, c1)
                    insertCurrencyRate(db, date, 10350.0, c2)
                    insertCurrencyRate(db, date, 12110.0, c3)
                    insertCurrencyRate(db, date, 13440.0, c4)
                }
                "br" -> {
                    val mainId = insertCurrency(
                        db,
                        "Brazilian real",
                        "сўм",
                        "BRL",
                        prefix = true,
                        main = true
                    )
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 5.771, c1)
                    insertCurrencyRate(db, date, 6.751, c2)
                    insertCurrencyRate(db, date, 7.493, c3)
                }
                "za" -> {
                    val mainId = insertCurrency(
                        db,
                        "South African Rand",
                        "R",
                        "ZAR",
                        prefix = true,
                        main = true
                    )
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 16.26, c1)
                    insertCurrencyRate(db, date, 19.02, c2)
                    insertCurrencyRate(db, date, 21.11, c3)
                }
                "ro" -> {
                    val mainId = insertCurrency(
                        db,
                        "Romanian leu",
                        "lei",
                        "RON",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 4.369, c1)
                    insertCurrencyRate(db, date, 5.111, c2)
                    insertCurrencyRate(db, date, 5.673, c3)
                }
                "md" -> {
                    val mainId = insertCurrency(
                        db,
                        "Leu moldovenesc",
                        "L",
                        "MDL",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 17.1, c1)
                    insertCurrencyRate(db, date, 20.0, c2)
                    insertCurrencyRate(db, date, 22.2, c3)
                }
                "bg" -> {
                    val mainId = insertCurrency(
                        db,
                        "Bulgarian lev",
                        "лв",
                        "BGN",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 1.672, c1)
                    insertCurrencyRate(db, date, 1.956, c2)
                    insertCurrencyRate(db, date, 2.171, c3)
                }
                "ca" -> {
                    val mainId = insertCurrency(
                        db,
                        "Canadian dollar",
                        "лв",
                        "CAD",
                        prefix = true,
                        main = true
                    )
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 1.332, c1)
                    insertCurrencyRate(db, date, 1.558, c2)
                    insertCurrencyRate(db, date, 1.729, c3)
                }
                "th" -> {
                    val mainId = insertCurrency(db, "บาท", "лв", "THB", prefix = true, main = true)
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 31.19, c1)
                    insertCurrencyRate(db, date, 36.48, c2)
                    insertCurrencyRate(db, date, 40.49, c3)
                }
                "pl" -> {
                    val mainId =
                        insertCurrency(db, "Polish złoty", "zł", "PLN", prefix = false, main = true)
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 3.956, c1)
                    insertCurrencyRate(db, date, 4.628, c2)
                    insertCurrencyRate(db, date, 5.137, c3)
                }
                "in" -> {
                    val mainId =
                        insertCurrency(db, "Indian rupee", "₹", "INR", prefix = true, main = true)
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 78.65, c1)
                    insertCurrencyRate(db, date, 92.0, c2)
                    insertCurrencyRate(db, date, 102.1, c3)
                }
                "cz" -> {
                    val mainId =
                        insertCurrency(db, "Koruna Česká", "Kč", "CZK", prefix = false, main = true)
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 23.3, c1)
                    insertCurrencyRate(db, date, 27.25, c2)
                    insertCurrencyRate(db, date, 30.25, c3)
                }
                "tr" -> {
                    val mainId =
                        insertCurrency(db, "Türk lirası", "₺", "TRY", prefix = true, main = true)
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 8.367, c1)
                    insertCurrencyRate(db, date, 9.787, c2)
                    insertCurrencyRate(db, date, 10.86, c3)
                }
                "kz" -> {
                    val mainId = insertCurrency(
                        db,
                        "Казахстанский тенге",
                        "₸",
                        "KZT",
                        prefix = false,
                        main = true
                    )
                    val c1 = insertCurrency(
                        db,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = true
                    )
                    val c2 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c3 = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = false)
                    val c4 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 5.507, c1)
                    insertCurrencyRate(db, date, 436.9, c2)
                    insertCurrencyRate(db, date, 511.1, c3)
                    insertCurrencyRate(db, date, 567.3, c4)
                }
                else -> {
                    val mainId = insertCurrency(db, "Euro", "€", "EUR", prefix = true, main = true)
                    val c1 =
                        insertCurrency(db, "US Dollar", "$", "USD", prefix = true, main = false)
                    val c2 = insertCurrency(
                        db,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = GregorianCalendar(2020, Calendar.OCTOBER, 30).time
                    insertCurrencyRate(db, date, 1.0, mainId)
                    insertCurrencyRate(db, date, 0.8548, c1)
                    insertCurrencyRate(db, date, 1.11, c2)
                }
            }
        }
        //Recreate main currency if needed
        getMainCurrency(db)
    }

    private fun populateCategories(context: Context, db: SupportSQLiteDatabase) {
        val cursor = db.query("SELECT COUNT(*) FROM Category") ?: return
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
            var parentName = context.getString(R.string.db_category1_salary)
            val c1 = insertCategory(db, parentName, true)
            insertCategory(
                db,
                context.getString(R.string.db_category1_sub1_basic),
                parentName,
                true,
                c1
            )
            insertCategory(
                db,
                context.getString(R.string.db_category1_sub2_bonus),
                parentName,
                true,
                c1
            )
            insertCategory(
                db,
                context.getString(R.string.db_category1_sub3_overtime),
                parentName,
                true,
                c1
            )
            parentName = context.getString(R.string.db_category2_automobile)
            val c2 = insertCategory(db, parentName, false)
            insertCategory(
                db,
                context.getString(R.string.db_category2_sub1_gasoline),
                parentName,
                false,
                c2
            )
            insertCategory(
                db,
                context.getString(R.string.db_category2_sub2_repair),
                parentName,
                false,
                c2
            )
            insertCategory(
                db,
                context.getString(R.string.db_category2_sub3_service),
                parentName,
                false,
                c2
            )
            parentName = context.getString(R.string.db_category3_food)
            val c3 = insertCategory(db, parentName, false)
            insertCategory(
                db,
                context.getString(R.string.db_category3_sub1_products),
                parentName,
                false,
                c3
            )
            insertCategory(
                db,
                context.getString(R.string.db_category3_sub2_lunch),
                parentName,
                false,
                c3
            )
            insertCategory(
                db,
                context.getString(R.string.db_category3_sub3_restaurant),
                parentName,
                false,
                c3
            )
            parentName = context.getString(R.string.db_category4_bills)
            val c4 = insertCategory(db, parentName, false)
            insertCategory(
                db,
                context.getString(R.string.db_category4_sub1_internet),
                parentName,
                false,
                c4
            )
            insertCategory(
                db,
                context.getString(R.string.db_category4_sub2_phone),
                parentName,
                false,
                c4
            )
            insertCategory(
                db,
                context.getString(R.string.db_category4_sub3_electricity),
                parentName,
                false,
                c4
            )
            insertCategory(
                db,
                context.getString(R.string.db_category4_sub4_rent),
                parentName,
                false,
                c4
            )
        }
        cursor.close()
    }

    private fun populateAccounts(context: Context, db: SupportSQLiteDatabase) {
        val cursor = db.query("SELECT COUNT(*) FROM Account") ?: return
        if (cursor.moveToNext() && cursor.getInt(0) <= 0) {
            val currencyId = getMainCurrency(db)
            insertAccount(
                db,
                context.getString(R.string.db_account_cash),
                AccountType.Cash,
                currencyId
            )
            insertAccount(
                db,
                context.getString(R.string.db_account_creditcard),
                AccountType.CreditCard,
                currencyId
            )
            insertAccount(
                db,
                context.getString(R.string.db_account_bankaccount),
                AccountType.BankAccount,
                currencyId
            )
        }
        cursor.close()
    }

    private fun lastCategoryId(db: SupportSQLiteDatabase): Int =
        db.query("SELECT CategoryID from Category ORDER BY 1 DESC LIMIT 1").use { cursor ->
            if (cursor.moveToNext())
                cursor.getInt(0)
            else
                0
        }

    private fun insertCategory(db: SupportSQLiteDatabase, name: String, income: Boolean): Int {
        val id = lastCategoryId(db) + 1
        db.execSQL(
            "INSERT INTO Category (CategoryID, Name, FullName, IsIncome, SyncId) VALUES (?,?,?,?,?)",
            arrayOf(id, name, name, income, newUUID())
        )
        return id
    }

    private fun insertCategory(
        db: SupportSQLiteDatabase,
        name: String,
        parentFullName: String,
        income: Boolean,
        parentId: Int
    ) {
        val id = lastCategoryId(db) + 1
        db.execSQL(
            "INSERT INTO Category (CategoryID, Name, FullName, IsIncome, ParentCategoryCategoryID, SyncId) VALUES (?,?,?,?,?,?)",
            arrayOf(
                id,
                name,
                "$parentFullName:$name",
                income,
                parentId,
                newUUID()
            )
        )
    }

    private fun lastCurrencyId(db: SupportSQLiteDatabase): Int =
        db.query("SELECT CurrencyID from Currency ORDER BY 1 DESC LIMIT 1").use { cursor ->
            if (cursor.moveToNext())
                cursor.getInt(0)
            else
                0
        }

    private fun insertCurrency(
        db: SupportSQLiteDatabase,
        name: String,
        suffix: String,
        isoCode: String,
        prefix: Boolean,
        main: Boolean
    ): Int {
        val id = lastCurrencyId(db) + 1
        db.execSQL(
            "INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain, SyncId) VALUES (?,?,?,?,?,?,?,?)",
            arrayOf(id, name, isoCode, suffix, prefix, 2, main, newUUID())
        )
        db.query("SELECT CurrencyID FROM Currency ORDER BY CurrencyID DESC LIMIT 1")
            .use { cursor -> return if (cursor.moveToNext()) cursor.getInt(0) else -1 }
    }

    private fun lastCurrencyRateId(db: SupportSQLiteDatabase): Int =
        db.query("SELECT RateID from CurrencyRate ORDER BY 1 DESC LIMIT 1").use { cursor ->
            if (cursor.moveToNext())
                cursor.getInt(0)
            else
                0
        }

    private fun insertCurrencyRate(
        db: SupportSQLiteDatabase,
        date: Date,
        rate: Double,
        currencyId: Int
    ) {
        val id = lastCurrencyRateId(db) + 1
        db.execSQL(
            "INSERT INTO CurrencyRate (RateID, ParentCurrencyCurrencyID, Date, Rate, SyncId) VALUES (?,?,?,?,?)",
            arrayOf(
                id,
                currencyId,
                DateTypeConverter.toString(date),
                rate,
                newUUID()
            )
        )
    }

    private fun getMainCurrency(db: SupportSQLiteDatabase): Int {
        var id = -1
        db.query("SELECT CurrencyID FROM Currency WHERE IsMain=1").use { cursor ->
            if (cursor.moveToNext())
                id = cursor.getInt(0)

        }
        if (id <= 0) {
            id = insertCurrency(db, "US dollar", "USD", "$", prefix = true, main = true)
            if (id > 0) {
                db.query(
                    "SELECT COUNT(*) FROM CurrencyRate ParentCurrencyCurrencyID=?",
                    arrayOf<Any>(id)
                ).use { cursor ->
                    if (cursor.moveToNext() && cursor.getInt(0) <= 0)
                        insertCurrencyRate(db, Date(), 1.0, id)
                }
            }
        }
        return id
    }

    private fun lastAccountId(db: SupportSQLiteDatabase): Int =
        db.query("SELECT AccountID from Account ORDER BY 1 DESC LIMIT 1").use { cursor ->
            if (cursor.moveToNext())
                cursor.getInt(0)
            else
                0
        }

    private fun insertAccount(
        db: SupportSQLiteDatabase,
        name: String,
        type: AccountType,
        currencyId: Int
    ) {
        val id = lastAccountId(db) + 1
        db.execSQL(
            "INSERT INTO Account (AccountID, Name, Type, IsOpen, ConsiderBalance, CurrencyCurrencyID, SyncId) VALUES (?,?,?,1,1,?,?)",
            arrayOf(
                id,
                name,
                AccountTypeTypeConverter.toInt(type),
                currencyId,
                newUUID()
            )
        )
    }
}
