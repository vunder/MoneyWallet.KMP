package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbMetadata
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.DbType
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

    override fun validateMaxLength(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Int): Int =
            if (maxLength > Int.MAX_VALUE)
                Int.MAX_VALUE
            else
                maxLength

    override fun validateOwnerDbType(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Int): Any {
        var tn = typeName
        if (tn.contains("("))
            tn = tn.substring(0, typeName.indexOf("("))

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

    override fun validateType(ownerType: Any): Class<*> {
        return when (ownerType as SqliteType) {
            SqliteType.Integer ->
                Long::class.java
            SqliteType.Real ->
                Double::class.java
            SqliteType.Text ->
                String::class.java
            SqliteType.Blob ->
                Any::class.java
            else ->
                throw Exception("this DbType $ownerType is not supported")
        }
    }

    override fun validateDbType(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Int): DbType {
        var tn = typeName
        if (tn.contains("("))
            tn = tn.substring(0, typeName.indexOf("("))

        when (tn.toLowerCase(Locale.getDefault())) {
            "bit" ->
                return DbType.Boolean
            "integer",
            "bigint" ->
                return DbType.Int64
            "numeric",
            "real" ->
                return DbType.Double
            "decimal" ->
                return DbType.Decimal
            "blob",
            "image" ->
                return DbType.Binary
            "datetime" ->
                return DbType.DateTime
            "text" ->
                return DbType.String
        }
        throw Exception("this type name $tn is not supported")
    }

    override fun validateIsReadonly(columnDefinition: SyncColumn): Boolean =
            false

    override fun isNumericType(typeName: String): Boolean {
        var tn = typeName.toLowerCase(Locale.getDefault())

        if (tn.contains("("))
            tn = typeName.substring(0, tn.indexOf("("))

        return tn == "numeric" || tn == "decimal" || tn == "real"
    }

    override fun supportScale(typeName: String): Boolean {
        val tn = typeName.toLowerCase(Locale.getDefault())
        return tn == "numeric" || tn == "decimal" || tn == "real"
    }

    override fun validatePrecisionAndScale(columnDefinition: SyncColumn): Pair<Byte, Byte> =
            Pair(columnDefinition.precision, columnDefinition.scale)

    override fun validatePrecision(columnDefinition: SyncColumn): Byte =
            columnDefinition.precision
}
