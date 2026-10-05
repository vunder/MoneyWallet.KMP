package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid
import kotlinx.coroutines.test.runTest

class Migration34Test : MigrationTestBase() {
    /** Migration34 must rebuild FTS tables (dropping duplicated rows) and restore their triggers. */
    @Test
    fun migration34RecreatesFtsTables() = runTest {
        val currencyId = Uuid.random().toString()
        helper.createDatabase(33).apply {
            // FTS state of a v33 database (created outside Room schema)
            execSQL("CREATE VIRTUAL TABLE AccountFts USING fts5(id, Name, tokenize='unicode61 remove_diacritics 2')")
            execSQL("CREATE TRIGGER account_fts_insert AFTER INSERT ON Account BEGIN INSERT INTO AccountFts(id, Name) VALUES(new.AccountID, new.Name); END")
            execSQL("INSERT INTO Currency (CurrencyID, Name, ISOCode, IsPrefix, Digits, IsMain) VALUES('$currencyId', 'Ruble', 'RUB', 0, 2, 1)")
            execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance) VALUES('${Uuid.random()}', 'Wallet', 0, '$currencyId', 1, 1)")
            // Duplicated FTS row (trigger already added one), as left by a broken earlier update
            execSQL("INSERT INTO AccountFts(id, Name) SELECT AccountID, Name FROM Account")
            assertEquals(2, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Wallet'"))
            close()
        }

        helper.runMigrationsAndValidate(34, migrations).apply {
            assertEquals(1, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Wallet'"))
            // Triggers must keep the index in sync after migration
            execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance) SELECT randomblob(16), 'Card', 0, CurrencyID, 1, 1 FROM Currency")
            assertEquals(1, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Card'"))
            close()
        }
    }
}
