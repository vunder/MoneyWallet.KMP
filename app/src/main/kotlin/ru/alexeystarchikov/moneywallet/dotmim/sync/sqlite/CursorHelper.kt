package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import android.database.Cursor
import android.database.Cursor.*
import androidx.core.database.getBlobOrNull
import androidx.core.database.getFloatOrNull
import androidx.core.database.getIntOrNull
import androidx.core.database.getStringOrNull
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.DbType

object CursorHelper {
    fun Cursor.getValue(columnIndex: Int): Any? =
            when (this.getType(columnIndex)) {
                FIELD_TYPE_NULL -> null
                FIELD_TYPE_INTEGER -> this.getIntOrNull(columnIndex)
                FIELD_TYPE_FLOAT -> this.getFloatOrNull(columnIndex)
                FIELD_TYPE_STRING -> this.getStringOrNull(columnIndex)
                FIELD_TYPE_BLOB -> this.getBlobOrNull(columnIndex)
                else -> null
            }

    fun Int.getDataType(): String =
            when (this) {
                FIELD_TYPE_INTEGER -> "7"
                FIELD_TYPE_STRING -> "17"
                FIELD_TYPE_FLOAT -> "4"
                FIELD_TYPE_BLOB -> "12"
                else -> "?"
            }

    fun String.fromDataType(): Int =
            when (this) {
                "7" -> FIELD_TYPE_INTEGER
                "17" -> FIELD_TYPE_STRING
                "4" -> FIELD_TYPE_FLOAT
                "12" -> FIELD_TYPE_BLOB
                else -> FIELD_TYPE_NULL
            }

    fun Int.getDbType(): DbType =
            when (this) {
                FIELD_TYPE_INTEGER -> DbType.Int64
                FIELD_TYPE_STRING -> DbType.String
                FIELD_TYPE_FLOAT -> DbType.Double
                FIELD_TYPE_BLOB -> DbType.Binary
                else -> DbType.AnsiString
            }

    fun Int.toOriginalTypeName(): String =
            when (this) {
                FIELD_TYPE_INTEGER -> "Integer"
                FIELD_TYPE_STRING -> "Text"
                FIELD_TYPE_FLOAT -> "Real"
                FIELD_TYPE_BLOB -> "Blob"
                else -> "?"
            }
}
