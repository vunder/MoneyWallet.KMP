package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import java.util.*

object UUIDTypeConverter {
    @TypeConverter
    fun fromUUID(value: UUID): String {
        return value.toString().uppercase()
    }

    @TypeConverter
    fun toUUID(value: String): UUID {
        return UUID.fromString(value)
    }
}
