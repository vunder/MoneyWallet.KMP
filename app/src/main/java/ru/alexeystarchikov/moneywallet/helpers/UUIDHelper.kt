package ru.alexeystarchikov.moneywallet.helpers

import android.content.Intent
import android.content.SharedPreferences
import android.database.Cursor
import android.os.BaseBundle
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import java.util.*

fun UUID.isEmpty(): Boolean = this == emptyGuid()

fun UUID.isNotEmpty(): Boolean = this != emptyGuid()

inline fun UUID.ifEmpty(defaultValue: () -> UUID) =
    if (isEmpty()) defaultValue() else this

fun UUID.asString() = UUIDTypeConverter.fromUUID(this)!!

fun String.toUUID() = UUIDTypeConverter.toUUID(this)!!

fun emptyGuid(): UUID = UUID.fromString("00000000-0000-0000-0000-000000000000")

fun Cursor.getUUID(columnIndex: Int): UUID? {
    if (this.isNull(columnIndex))
        return null

    val value = this.getString(columnIndex)
    return if (value.isNullOrBlank())
        null
    else
        UUIDTypeConverter.toUUID(value)
}

fun BaseBundle.getUUID(key: String): UUID {
    val value = this.getString(key)
    return if (value.isNullOrBlank())
        emptyGuid()
    else
        UUIDTypeConverter.toUUID(value)!!
}

fun BaseBundle.putUUID(key: String, value: UUID) {
    if (!value.isEmpty())
        this.putString(key, UUIDTypeConverter.fromUUID(value))
}

fun Intent.putUUID(key: String, value: UUID): Intent {
    this.putExtra(key, UUIDTypeConverter.fromUUID(value))
    return this
}

fun SharedPreferences.Editor.putUUID(key: String, value: UUID): SharedPreferences.Editor =
    this.putString(key, UUIDTypeConverter.fromUUID(value))

fun SharedPreferences.getUUID(key: String): UUID {
    val value = this.getString(key, "")
    if (value.isNullOrBlank())
        return emptyGuid()
    return UUIDTypeConverter.toUUID(value)!!
}
