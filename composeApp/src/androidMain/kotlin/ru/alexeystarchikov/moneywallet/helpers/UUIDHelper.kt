package ru.alexeystarchikov.moneywallet.helpers

import android.content.Intent
import android.content.SharedPreferences
import android.database.Cursor
import kotlin.uuid.Uuid

fun Cursor.getUUID(columnIndex: Int): Uuid? {
    if (this.isNull(columnIndex))
        return null

    val value = this.getString(columnIndex)
    return if (value.isNullOrBlank())
        null
    else
        value.toUUID()
}

fun Intent.putUUID(key: String, value: Uuid): Intent {
    this.putExtra(key, value.asString())
    return this
}

fun SharedPreferences.Editor.putUUID(key: String, value: Uuid): SharedPreferences.Editor =
    this.putString(key, value.asString())

fun SharedPreferences.getUUID(key: String): Uuid {
    val value = this.getString(key, "")
    if (value.isNullOrBlank())
        return emptyGuid()
    return value.toUUID()
}
