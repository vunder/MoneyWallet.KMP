package ru.alexeystarchikov.moneywallet.dotmim.sync.builders

import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.DbType

abstract class DbMetadata {
    /**
     * Validate if a column definition is actualy supported by the provider
     */
    abstract fun isValid(columnDefinition: SyncColumn): Boolean

    /**
     * Gets and validate a max length issued from the database definition
     */
    abstract fun validateMaxLength(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Long): Int

    /**
     * Get a datastore DbType from a datastore type name
     */
    abstract fun validateOwnerDbType(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Long): Any

    /**
     * Get a managed type from a datastore dbType
     */
    abstract fun validateType(ownerType: Any): Any

    /**
     * Get a DbType from a datastore type name
     */
    abstract fun validateDbType(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Long): DbType
}
