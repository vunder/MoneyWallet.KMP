package ru.alexeystarchikov.moneywallet.helpers

import androidx.sqlite.SQLiteStatement
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid
import kotlin.uuid.toKotlinUuid

fun emptyGuid(): Uuid = Uuid.NIL

fun Uuid.isEmpty(): Boolean = this == emptyGuid()

fun Uuid.isNotEmpty(): Boolean = this != emptyGuid()

inline fun Uuid.ifEmpty(defaultValue: () -> Uuid?) =
    if (isEmpty()) defaultValue() else this

inline fun Uuid?.ifNullOrEmpty(defaultValue: () -> Uuid?) =
    if (this == null || isEmpty()) defaultValue() else this

fun Uuid.Companion.new() = UUIDv7.randomUUID().toKotlinUuid()

fun Uuid.asString() = UUIDTypeConverter.fromUUID(this)!!

fun String.toUUID() = UUIDTypeConverter.toUUID(this)!!

fun SQLiteStatement.getUUID(columnIndex: Int): Uuid? {
    if (this.isNull(columnIndex))
        return null

    if (this.isNull(columnIndex))
        return null

    val value = this.getText(columnIndex)
    return if (value.isBlank())
        null
    else
        UUIDTypeConverter.toUUID(value)
}
