package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.AndroidSQLiteDriver

actual fun getSQLiteDriver(): SQLiteDriver = AndroidSQLiteDriver()
