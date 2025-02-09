@file:OptIn(ExperimentalUuidApi::class, ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.helpers

import UUIDv7
import android.content.Intent
import android.content.SharedPreferences
import android.database.Cursor
import android.os.BaseBundle
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toKotlinUuid

fun Uuid.Companion.new() = UUIDv7.randomUUID().toKotlinUuid()

fun Uuid.isEmpty(): Boolean = this == emptyGuid()

fun Uuid.isNotEmpty(): Boolean = this != emptyGuid()

inline fun Uuid.ifEmpty(defaultValue: () -> Uuid?) =
    if (isEmpty()) defaultValue() else this

inline fun Uuid?.ifNullOrEmpty(defaultValue: () -> Uuid?) =
    if (this == null || isEmpty()) defaultValue() else this

fun Uuid.asString() = UUIDTypeConverter.fromUUID(this)!!

fun String.toUUID() = UUIDTypeConverter.toUUID(this)!!

fun emptyGuid(): Uuid = Uuid.NIL

fun Cursor.getUUID(columnIndex: Int): Uuid? {
    if (this.isNull(columnIndex))
        return null

    val value = this.getString(columnIndex)
    return if (value.isNullOrBlank())
        null
    else
        UUIDTypeConverter.toUUID(value)
}

fun BaseBundle.getUUID(key: String): Uuid {
    val value = this.getString(key)
    return if (value.isNullOrBlank())
        emptyGuid()
    else
        UUIDTypeConverter.toUUID(value)!!
}

fun Intent.putUUID(key: String, value: Uuid): Intent {
    this.putExtra(key, UUIDTypeConverter.fromUUID(value))
    return this
}

fun SharedPreferences.Editor.putUUID(key: String, value: Uuid): SharedPreferences.Editor =
    this.putString(key, UUIDTypeConverter.fromUUID(value))

fun SharedPreferences.getUUID(key: String): Uuid {
    val value = this.getString(key, "")
    if (value.isNullOrBlank())
        return emptyGuid()
    return UUIDTypeConverter.toUUID(value)!!
}
