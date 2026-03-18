package ru.alexeystarchikov.moneywallet.extensions

import androidx.savedstate.SavedStateReader
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

fun SavedStateReader.getUuidOrNull(key: String): Uuid? =
    getStringOrNull(key)?.let { UUIDTypeConverter.toUUID(it) }
