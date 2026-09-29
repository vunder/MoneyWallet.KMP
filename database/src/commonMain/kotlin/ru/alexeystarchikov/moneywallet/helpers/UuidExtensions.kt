package ru.alexeystarchikov.moneywallet.helpers

import androidx.sqlite.SQLiteStatement
import kotlin.uuid.Uuid

fun emptyGuid(): Uuid = Uuid.NIL

fun Uuid.isEmpty(): Boolean = this == emptyGuid()

fun Uuid.isNotEmpty(): Boolean = this != emptyGuid()

inline fun Uuid.ifEmpty(defaultValue: () -> Uuid?) =
    if (isEmpty()) defaultValue() else this

inline fun Uuid?.ifNullOrEmpty(defaultValue: () -> Uuid?) =
    if (this == null || isEmpty()) defaultValue() else this

fun Uuid.Companion.new() = UUIDv7.randomUUID()

fun Uuid.asString() = this.toString().uppercase()

fun String.toUUID() = Uuid.parse(this)

fun SQLiteStatement.getUuid(columnIndex: Int): Uuid? {
    if (this.isNull(columnIndex))
        return null

    if (this.isNull(columnIndex))
        return null

    val value = this.getText(columnIndex)
    return if (value.isBlank())
        null
    else
        value.toUUID()
}
