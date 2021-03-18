package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncSet(
        /**
         * Gets or Sets the sync set tables
         */
        @SerializedName("t")
        var tables: SyncTables,

        /**
         * Gets or Sets an array of every SchemaRelation belong to this Schema
         */
        @SerializedName("r")
        var relations: SyncRelations,

        /**
         * Filters applied on tables
         */
        @SerializedName("f")
        var filters: SyncFilters
) {
    val hasTables: Boolean
        get() = tables.isNotEmpty()

    val hasColumns: Boolean
        get() = tables.flatMap { it.columns ?: emptyList() }.isNotEmpty()

    /**
     * Ensure all tables, filters and relations has the correct reference to this schema
     */
    fun ensureSchema() {
        this.tables.ensureTables(this)
        this.relations.ensureRelations(this)
        this.filters.ensureFilters(this)
    }
}
