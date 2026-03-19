package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

actual fun getSQLiteDriver(): SQLiteDriver =
    BundledSQLiteDriver()
