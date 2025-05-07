package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.SQLiteConnection
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.db_account_bankaccount
import moneywallet.composeapp.generated.resources.db_account_cash
import moneywallet.composeapp.generated.resources.db_account_creditcard
import moneywallet.composeapp.generated.resources.db_category1_salary
import moneywallet.composeapp.generated.resources.db_category1_sub1_basic
import moneywallet.composeapp.generated.resources.db_category1_sub2_bonus
import moneywallet.composeapp.generated.resources.db_category1_sub3_overtime
import moneywallet.composeapp.generated.resources.db_category2_automobile
import moneywallet.composeapp.generated.resources.db_category2_sub1_gasoline
import moneywallet.composeapp.generated.resources.db_category2_sub2_repair
import moneywallet.composeapp.generated.resources.db_category2_sub3_service
import moneywallet.composeapp.generated.resources.db_category3_food
import moneywallet.composeapp.generated.resources.db_category3_sub1_products
import moneywallet.composeapp.generated.resources.db_category3_sub2_lunch
import moneywallet.composeapp.generated.resources.db_category3_sub3_restaurant
import moneywallet.composeapp.generated.resources.db_category4_bills
import moneywallet.composeapp.generated.resources.db_category4_sub1_internet
import moneywallet.composeapp.generated.resources.db_category4_sub2_phone
import moneywallet.composeapp.generated.resources.db_category4_sub3_electricity
import moneywallet.composeapp.generated.resources.db_category4_sub4_rent
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

internal class DatabasePopulator {
    suspend fun populate(connection: SQLiteConnection) {
        populateCurrencies(connection)
        populateCategories(connection)
        populateAccounts(connection)
    }

    private fun newUUID() = UUIDTypeConverter.fromUUID(Uuid.new())!!

    private fun populateCurrencies(connection: SQLiteConnection) {
        val noCurrency = connection.prepare("SELECT COUNT(*) FROM Currency").use { cursor ->
            return@use cursor.step() && cursor.getInt(0) <= 0
        }
        if (noCurrency) {
            val code = currentPlatform.country.ifBlank { currentPlatform.language }.lowercase()
            when (code) {
                "us" -> {
                    val mainId =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = true
                        )
                    val c1 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c2 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 1.17, c1)
                    insertCurrencyRate(connection, date, 1.298, c2)
                }

                "ru" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 79.33, c1)
                    insertCurrencyRate(connection, date, 92.8, c2)
                    insertCurrencyRate(connection, date, 103.0, c3)
                }

                "gb" -> {
                    val mainId =
                        insertCurrency(
                            connection,
                            "Pound sterling",
                            "£",
                            "GBP",
                            prefix = true,
                            main = true
                        )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 0.7702, c1)
                    insertCurrencyRate(connection, date, 0.901, c2)
                }

                "ua" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Українська гривня",
                        "₴",
                        "UAH",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 29.13, c1)
                    insertCurrencyRate(connection, date, 34.07, c2)
                    insertCurrencyRate(connection, date, 37.82, c3)
                }

                "by" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Беларускі рубе́ль",
                        "Br",
                        "BYR",
                        prefix = false,
                        main = true
                    )
                    val c1 = insertCurrency(
                        connection,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = false
                    )
                    val c2 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c3 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c4 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 0.03304, c1)
                    insertCurrencyRate(connection, date, 2.622, c2)
                    insertCurrencyRate(connection, date, 3.067, c3)
                    insertCurrencyRate(connection, date, 3.404, c4)
                }

                "kg" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Киргизский сом",
                        "сом",
                        "KGS",
                        prefix = false,
                        main = true
                    )
                    val c1 = insertCurrency(
                        connection,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = false
                    )
                    val c2 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val c4 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 1.033, c1)
                    insertCurrencyRate(connection, date, 81.92, c2)
                    insertCurrencyRate(connection, date, 95.83, c3)
                    insertCurrencyRate(connection, date, 106.4, c4)
                }

                "uz" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Узбекский сум",
                        "сўм",
                        "UZS",
                        prefix = false,
                        main = true
                    )
                    val c1 = insertCurrency(
                        connection,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = false
                    )
                    val c2 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c3 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c4 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 130.4, c1)
                    insertCurrencyRate(connection, date, 10350.0, c2)
                    insertCurrencyRate(connection, date, 12110.0, c3)
                    insertCurrencyRate(connection, date, 13440.0, c4)
                }

                "br" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Brazilian real",
                        "сўм",
                        "BRL",
                        prefix = true,
                        main = true
                    )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 5.771, c1)
                    insertCurrencyRate(connection, date, 6.751, c2)
                    insertCurrencyRate(connection, date, 7.493, c3)
                }

                "za" -> {
                    val mainId = insertCurrency(
                        connection,
                        "South African Rand",
                        "R",
                        "ZAR",
                        prefix = true,
                        main = true
                    )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 16.26, c1)
                    insertCurrencyRate(connection, date, 19.02, c2)
                    insertCurrencyRate(connection, date, 21.11, c3)
                }

                "ro" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Romanian leu",
                        "lei",
                        "RON",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 4.369, c1)
                    insertCurrencyRate(connection, date, 5.111, c2)
                    insertCurrencyRate(connection, date, 5.673, c3)
                }

                "md" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Leu moldovenesc",
                        "L",
                        "MDL",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 17.1, c1)
                    insertCurrencyRate(connection, date, 20.0, c2)
                    insertCurrencyRate(connection, date, 22.2, c3)
                }

                "bg" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Bulgarian lev",
                        "лв",
                        "BGN",
                        prefix = false,
                        main = true
                    )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 1.672, c1)
                    insertCurrencyRate(connection, date, 1.956, c2)
                    insertCurrencyRate(connection, date, 2.171, c3)
                }

                "ca" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Canadian dollar",
                        "лв",
                        "CAD",
                        prefix = true,
                        main = true
                    )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 1.332, c1)
                    insertCurrencyRate(connection, date, 1.558, c2)
                    insertCurrencyRate(connection, date, 1.729, c3)
                }

                "th" -> {
                    val mainId =
                        insertCurrency(connection, "บาท", "лв", "THB", prefix = true, main = true)
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 31.19, c1)
                    insertCurrencyRate(connection, date, 36.48, c2)
                    insertCurrencyRate(connection, date, 40.49, c3)
                }

                "pl" -> {
                    val mainId =
                        insertCurrency(
                            connection,
                            "Polish złoty",
                            "zł",
                            "PLN",
                            prefix = false,
                            main = true
                        )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 3.956, c1)
                    insertCurrencyRate(connection, date, 4.628, c2)
                    insertCurrencyRate(connection, date, 5.137, c3)
                }

                "in" -> {
                    val mainId =
                        insertCurrency(
                            connection,
                            "Indian rupee",
                            "₹",
                            "INR",
                            prefix = true,
                            main = true
                        )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 78.65, c1)
                    insertCurrencyRate(connection, date, 92.0, c2)
                    insertCurrencyRate(connection, date, 102.1, c3)
                }

                "cs", "cz" -> {
                    val mainId =
                        insertCurrency(
                            connection,
                            "Koruna Česká",
                            "Kč",
                            "CZK",
                            prefix = false,
                            main = true
                        )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 23.3, c1)
                    insertCurrencyRate(connection, date, 27.25, c2)
                    insertCurrencyRate(connection, date, 30.25, c3)
                }

                "tr" -> {
                    val mainId =
                        insertCurrency(
                            connection,
                            "Türk lirası",
                            "₺",
                            "TRY",
                            prefix = true,
                            main = true
                        )
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c3 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 8.367, c1)
                    insertCurrencyRate(connection, date, 9.787, c2)
                    insertCurrencyRate(connection, date, 10.86, c3)
                }

                "kz" -> {
                    val mainId = insertCurrency(
                        connection,
                        "Казахстанский тенге",
                        "₸",
                        "KZT",
                        prefix = false,
                        main = true
                    )
                    val c1 = insertCurrency(
                        connection,
                        "Российский рубль",
                        "₽",
                        "RUB",
                        prefix = false,
                        main = true
                    )
                    val c2 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c3 =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = false)
                    val c4 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 5.507, c1)
                    insertCurrencyRate(connection, date, 436.9, c2)
                    insertCurrencyRate(connection, date, 511.1, c3)
                    insertCurrencyRate(connection, date, 567.3, c4)
                }

                else -> {
                    val mainId =
                        insertCurrency(connection, "Euro", "€", "EUR", prefix = true, main = true)
                    val c1 =
                        insertCurrency(
                            connection,
                            "US Dollar",
                            "$",
                            "USD",
                            prefix = true,
                            main = false
                        )
                    val c2 = insertCurrency(
                        connection,
                        "Pound sterling",
                        "£",
                        "GBP",
                        prefix = true,
                        main = false
                    )
                    val date = LocalDateTime(2020, 10, 30, 0, 0)
                    insertCurrencyRate(connection, date, 1.0, mainId)
                    insertCurrencyRate(connection, date, 0.8548, c1)
                    insertCurrencyRate(connection, date, 1.11, c2)
                }
            }
        }
        //Recreate main currency if needed
        getMainCurrency(connection)
    }

    private suspend fun populateCategories(connection: SQLiteConnection) {
        connection.prepare("SELECT COUNT(*) FROM Category").use { cursor ->
            if (cursor.step() && cursor.getInt(0) <= 0) {
                var parentName = getString(Res.string.db_category1_salary)
                val c1 = insertCategory(connection, parentName, true)
                insertCategory(
                    connection,
                    getString(Res.string.db_category1_sub1_basic),
                    parentName,
                    true,
                    c1
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category1_sub2_bonus),
                    parentName,
                    true,
                    c1
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category1_sub3_overtime),
                    parentName,
                    true,
                    c1
                )
                parentName = getString(Res.string.db_category2_automobile)
                val c2 = insertCategory(connection, parentName, false)
                insertCategory(
                    connection,
                    getString(Res.string.db_category2_sub1_gasoline),
                    parentName,
                    false,
                    c2
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category2_sub2_repair),
                    parentName,
                    false,
                    c2
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category2_sub3_service),
                    parentName,
                    false,
                    c2
                )
                parentName = getString(Res.string.db_category3_food)
                val c3 = insertCategory(connection, parentName, false)
                insertCategory(
                    connection,
                    getString(Res.string.db_category3_sub1_products),
                    parentName,
                    false,
                    c3
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category3_sub2_lunch),
                    parentName,
                    false,
                    c3
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category3_sub3_restaurant),
                    parentName,
                    false,
                    c3
                )
                parentName = getString(Res.string.db_category4_bills)
                val c4 = insertCategory(connection, parentName, false)
                insertCategory(
                    connection,
                    getString(Res.string.db_category4_sub1_internet),
                    parentName,
                    false,
                    c4
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category4_sub2_phone),
                    parentName,
                    false,
                    c4
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category4_sub3_electricity),
                    parentName,
                    false,
                    c4
                )
                insertCategory(
                    connection,
                    getString(Res.string.db_category4_sub4_rent),
                    parentName,
                    false,
                    c4
                )
            }
        }
    }

    private suspend fun populateAccounts(connection: SQLiteConnection) {
        connection.prepare("SELECT COUNT(*) FROM Account").use { cursor ->
            if (cursor.step() && cursor.getInt(0) <= 0) {
                val currencyId = getMainCurrency(connection)
                insertAccount(
                    connection,
                    getString(Res.string.db_account_cash),
                    AccountType.Cash,
                    currencyId
                )
                insertAccount(
                    connection,
                    getString(Res.string.db_account_creditcard),
                    AccountType.CreditCard,
                    currencyId
                )
                insertAccount(
                    connection,
                    getString(Res.string.db_account_bankaccount),
                    AccountType.BankAccount,
                    currencyId
                )
            }
        }
    }

    private fun insertCategory(connection: SQLiteConnection, name: String, income: Boolean): Uuid {
        val id = Uuid.new()
        connection.prepare("INSERT INTO Category (CategoryID, Name, FullName, IsIncome) VALUES (?,?,?,?)")
            .use {
                it.bindText(1, id.asString())
                it.bindText(2, name)
                it.bindText(3, name)
                it.bindBoolean(4, income)
                it.step()
            }
        return id
    }

    private fun insertCategory(
        connection: SQLiteConnection,
        name: String,
        parentFullName: String,
        income: Boolean,
        parentId: Uuid
    ) {
        connection.prepare("INSERT INTO Category (CategoryID, Name, FullName, IsIncome, ParentCategoryCategoryID) VALUES (?,?,?,?,?)")
            .use {
                it.bindText(1, newUUID())
                it.bindText(2, name)
                it.bindText(3, "$parentFullName:$name")
                it.bindBoolean(4, income)
                it.bindText(5, parentId.asString())
                it.step()
            }
    }

    private fun insertCurrency(
        connection: SQLiteConnection,
        name: String,
        suffix: String,
        isoCode: String,
        prefix: Boolean,
        main: Boolean
    ): Uuid {
        connection.prepare("INSERT INTO Currency (CurrencyID, Name, ISOCode, Suffix, IsPrefix, Digits, IsMain) VALUES (?,?,?,?,?,2,?)")
            .use {
                it.bindText(1, newUUID())
                it.bindText(2, name)
                it.bindText(3, isoCode)
                it.bindText(4, suffix)
                it.bindBoolean(5, prefix)
                it.bindBoolean(6, main)
                it.step()
            }
        val rowId = connection.prepare("SELECT last_insert_rowid()").use { cursor ->
            if (cursor.step())
                cursor.getText(0)
            else
                ""
        }

        connection.prepare("SELECT CurrencyID FROM Currency WHERE ROWID=? LIMIT 1").use { cursor ->
            cursor.bindText(1, rowId)
            return if (cursor.step())
                cursor.getUuid(0)!!
            else
                emptyGuid()
        }
    }

    private fun insertCurrencyRate(
        connection: SQLiteConnection,
        date: LocalDateTime,
        rate: Double,
        currencyId: Uuid
    ) {
        connection.prepare("INSERT INTO CurrencyRate (RateID, ParentCurrencyCurrencyID, Date, Rate) VALUES (?,?,?,?)")
            .use {
                it.bindText(1, newUUID())
                it.bindText(2, currencyId.asString())
                it.bindText(3, DateTypeConverter.toString(date))
                it.bindDouble(4, rate)
                it.step()
            }
    }

    private fun getMainCurrency(connection: SQLiteConnection): Uuid {
        var id = emptyGuid()
        connection.prepare("SELECT CurrencyID FROM Currency WHERE IsMain=1").use { cursor ->
            if (cursor.step())
                id = cursor.getUuid(0)!!
        }
        if (id.isEmpty()) {
            id = insertCurrency(connection, "US dollar", "USD", "$", prefix = true, main = true)
            if (id.isNotEmpty()) {
                connection.prepare("SELECT COUNT(*) FROM CurrencyRate ParentCurrencyCurrencyID=?")
                    .use { cursor ->
                        cursor.bindText(1, id.asString())
                        if (cursor.step() && cursor.getInt(0) <= 0)
                            insertCurrencyRate(connection, currentLocalDateTime(), 1.0, id)
                    }
            }
        }
        return id
    }

    private fun insertAccount(
        connection: SQLiteConnection,
        name: String,
        type: AccountType,
        currencyId: Uuid
    ) {
        connection.prepare("INSERT INTO Account (AccountID, Name, Type, IsOpen, ConsiderBalance, CurrencyCurrencyID) VALUES (?,?,?,1,1,?)")
            .use {
                it.bindText(1, newUUID())
                it.bindText(2, name)
                it.bindInt(3, AccountTypeTypeConverter.toInt(type))
                it.bindText(4, currencyId.asString())
                it.step()
            }
    }
}
