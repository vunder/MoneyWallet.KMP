package ru.alexeystarchikov.moneywallet.dotmim.sync.set

class SyncRelations() : ArrayList<SyncRelation>() {
    /**
     * Relation's schema
     */
    var schema: SyncSet? = null

    constructor(schema: SyncSet) : this() {
        this.schema = schema
    }

    /**
     * Since we don't serializer the reference to the schema, this method will reaffect the correct schema
     */
    fun ensureRelations(schema: SyncSet) {
        this.schema = schema
        this.forEach { it.ensureRelation(schema) }
    }

    override fun clear() {
        this.forEach { it.clear() }
        super.clear()
    }
}
