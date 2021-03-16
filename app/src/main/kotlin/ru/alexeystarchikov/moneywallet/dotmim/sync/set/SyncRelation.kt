package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncRelation(
        /**
         * Gets or Sets the relation name
         */
        @SerializedName("n")
        var RelationName: String,

        /**
         * Gets or Sets a list of columns that represent the parent key.
         */
        @SerializedName("pks")
        var parentKeys: List<SyncColumnIdentifier> = ArrayList(),

        /**
         * Gets or Sets a list of columns that represent the parent key.
         */
        @SerializedName("cks")
        var keys: List<SyncColumnIdentifier> = ArrayList()
) {
    /**
     * Gets the ShemaFilter's SyncSchema
     */
    var schema: SyncSet? = null

    /**
     * Ensure this relation has correct Schema reference
     */
    fun ensureRelation(schema: SyncSet) {
        this.schema = schema
    }
}
