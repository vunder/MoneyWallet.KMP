package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import java.util.*

object UUIDTypeConverter {
    @TypeConverter
    fun fromUUID(value: UUID?): String? = value?.toString()?.uppercase()

    @TypeConverter
    fun toUUID(value: String?): UUID? = if (value == null) null else UUID.fromString(value)
}
