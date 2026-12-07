package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import ru.alexeystarchikov.moneywallet.models.Account

/**
 * Tiered interest rate: converts legacy fixed `InterestRate` in `Account.AdditionalInfo` into a single
 * `InterestTiers` tier from 0. The legacy key is kept for older synced clients (ADR 0003).
 */
object Migration37 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(36, 37) {
        override fun doMigrate(connection: SQLiteConnection) {
            val updates = mutableListOf<Pair<Long, String>>()
            connection.prepare("SELECT rowid, AdditionalInfo FROM Account WHERE AdditionalInfo IS NOT NULL").use {
                while (it.step()) {
                    val info = it.getText(1)
                    val pairs = info.split('&').map { p -> p.substringBefore('=') to p.substringAfter('=', "") }
                    if (pairs.any { p -> p.first == Account.INTEREST_TIERS_INFO }) continue
                    val rate = pairs.firstOrNull { p -> p.first == Account.INTEREST_RATE_INFO }
                        ?.second?.toDoubleOrNull() ?: continue
                    // Fixed literal on purpose: migrations must not depend on live app code (InterestTiers JSON format)
                    updates += it.getLong(0) to
                        "$info&${Account.INTEREST_TIERS_INFO}=[{\"from\":0.0,\"rate\":$rate}]"
                }
            }
            updates.forEach { (id, info) ->
                connection.prepare("UPDATE Account SET AdditionalInfo=? WHERE rowid=?").use {
                    it.bindText(1, info)
                    it.bindLong(2, id)
                    it.step()
                }
            }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 23, 37)
        }
    }
}
