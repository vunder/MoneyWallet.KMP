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

    override fun validateOwnerDbType(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Long): Any {
        var tn = typeName
        if (tn.contains("("))
            tn = tn.substring(0, typeName.indexOf("("));

        when (tn.toLowerCase(Locale.getDefault())) {
            "bit",
            "integer",
            "bigint" ->
                return SqliteType.Integer
            "numeric",
            "decimal",
            "real" ->
                return SqliteType.Real
            "blob",
            "image" ->
                return SqliteType.Blob
            "datetime",
            "text" ->
                return SqliteType.Text

        }
        throw Exception("this type name $tn is not supported")
    }
}
