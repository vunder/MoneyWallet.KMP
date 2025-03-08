package ru.alexeystarchikov.moneywallet.helpers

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
