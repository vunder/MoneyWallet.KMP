package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import ru.alexeystarchikov.moneywallet.core.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

object UUIDTypeConverter {
    @JvmStatic
    @TypeConverter
    fun fromUUID(value: UUID?): String? = value?.toString()?.uppercase()

    @JvmStatic
    @TypeConverter
    fun toUUID(value: String?): UUID? = if (value.isNullOrBlank()) null else {
        try {
            UUID.fromString(value)
        } catch (e: Exception) {
            CrashesHelper.logError(
                e,
                "UUIDTypeConverter.toUUID",
                mutableMapOf("value" to value)
            )
            emptyGuid()
        }
    }
}
