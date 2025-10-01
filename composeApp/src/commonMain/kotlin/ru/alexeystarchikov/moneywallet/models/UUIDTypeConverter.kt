package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

object UUIDTypeConverter {
    @TypeConverter
    fun fromUUID(value: Uuid?): String? = value?.toString()?.uppercase()

    @TypeConverter
    fun toUUID(value: String?): Uuid? = if (value.isNullOrBlank()) null else {
        try {
            Uuid.parse(value)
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
