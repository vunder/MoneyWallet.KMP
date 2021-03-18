package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbMetadata
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import java.util.*

class SqliteDbMetadata : DbMetadata() {
    override fun isValid(columnDefinition: SyncColumn): Boolean {
        var typeName = columnDefinition.originalTypeName.toLowerCase(Locale.getDefault())

        if (typeName.contains("("))
            typeName = typeName.substring(0, typeName.indexOf("("))

        return when (typeName) {
            "integer",
            "decimal",
            "bit",
            "bigint",
            "numeric",
            "blob",
            "image",
            "datetime",
            "text",
            "real" ->
                true
            else ->
                false
        }
    }

    override fun validateMaxLength(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Long): Int =
            if (maxLength > Int.MAX_VALUE)
                Int.MAX_VALUE
            else
                maxLength.toInt()
}
