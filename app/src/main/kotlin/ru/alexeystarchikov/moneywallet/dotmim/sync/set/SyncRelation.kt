package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncRelation(
        /**
         * Gets or Sets the relation name
         */
        @SerializedName("n")
        var relationName: String,

        /**
         * Gets or Sets a list of columns that represent the parent key.
         */
        @SerializedName("pks")
        var parentKeys: ArrayList<SyncColumnIdentifier> = ArrayList(),

        /**
         * Gets or Sets a list of columns that represent the parent key.
         */
        @SerializedName("cks")
        var keys: ArrayList<SyncColumnIdentifier> = ArrayList()
) : SyncNamedItem<SyncRelation>() {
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

    /// <summary>
    /// Get child table
    /// </summary>
    fun getTable(): SyncTable? {
        if (this.schema == null || this.keys.isEmpty())
            return null

        val id = this.keys.first()

        return this.schema!!.tables[id.tableName, id.schemaName]
    }

    /**
     * Get parent table
     */
    fun getParentTable(): SyncTable? {
        if (this.schema == null || this.parentKeys.isEmpty())
            return null

        val id = this.parentKeys.first()

        return this.schema!!.tables[id.tableName, id.schemaName]
    }

    fun clone(): SyncRelation =
            SyncRelation(
                    this.relationName,
                    ArrayList(this.parentKeys.map { pk -> pk.clone() }),
                    ArrayList(this.keys.map { ck -> ck.clone() }),
            )

    fun clear() {
        this.keys.clear()
        this.parentKeys.clear()
        this.schema = null
    }

    override fun getAllNamesProperties(): List<String> =
            listOf(this.relationName)
}
