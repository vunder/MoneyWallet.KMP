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
)

