package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter
import kotlin.uuid.Uuid

object UUIDTypeConverter {
    @ColumnTypeConverter
    fun fromUUID(value: Uuid?): String? = value?.toString()?.uppercase()

    @ColumnTypeConverter
    fun toUUID(value: String?): Uuid? = if (value.isNullOrBlank()) null else {
        try {
            Uuid.parse(value)
        } catch (e: Exception) {
//            CrashesHelper.logError(
//                e,
//                "UUIDTypeConverter.toUUID",
//                mutableMapOf("value" to value)
//            )
            null
        }
    }
}
