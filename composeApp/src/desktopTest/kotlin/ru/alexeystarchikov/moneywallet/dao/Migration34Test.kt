package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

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

    /** Migration34 must create FTS triggers even when a v33 database had none. */
    @Test
    fun migration34CreatesMissingFtsTriggers() = runTest {
        val currencyId = Uuid.random().toString()
        helper.createDatabase(33).apply {
            execSQL("INSERT INTO Currency (CurrencyID, Name, ISOCode, IsPrefix, Digits, IsMain) VALUES('$currencyId', 'Ruble', 'RUB', 0, 2, 1)")
            close()
        }

        helper.runMigrationsAndValidate(34, migrations).apply {
            val expected = listOf("account", "receiver", "tag", "category", "project")
                .flatMap { listOf("${it}_fts_insert", "${it}_fts_update", "${it}_fts_delete") } +
                listOf(
                    "transaction_fts_insert", "transaction_fts_update", "transaction_fts_delete",
                    "receiver_name_tx_fts_update", "account_name_tx_fts_update",
                    "category_name_tx_fts_update", "project_name_tx_fts_update",
                    "tag_name_tx_fts_update", "tag_transaction_tx_fts_insert",
                    "tag_transaction_tx_fts_delete", "split_tx_fts_insert",
                    "split_tx_fts_update", "split_tx_fts_delete"
                )
            expected.forEach {
                assertEquals(1, query("SELECT COUNT(*) FROM sqlite_master WHERE type='trigger' AND name='$it'"), it)
            }

            // Insert / update / delete keep AccountFts in sync
            execSQL("INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance) SELECT randomblob(16), 'Card', 0, CurrencyID, 1, 1 FROM Currency")
            assertEquals(1, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Card'"))
            execSQL("UPDATE Account SET Name = 'Wallet'")
            assertEquals(0, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Card'"))
            assertEquals(1, query("SELECT COUNT(*) FROM AccountFts WHERE AccountFts MATCH 'Wallet'"))
            execSQL("DELETE FROM Account")
            assertEquals(0, query("SELECT COUNT(*) FROM AccountFts"))
            close()
        }
    }
}
