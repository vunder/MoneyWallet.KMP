package ru.alexeystarchikov.moneywallet.extensions

import androidx.savedstate.SavedStateReader
import kotlin.uuid.Uuid

fun SavedStateReader.getUuidOrNull(key: String): Uuid? =
    getStringOrNull(key)?.let { Uuid.parse(it) }
