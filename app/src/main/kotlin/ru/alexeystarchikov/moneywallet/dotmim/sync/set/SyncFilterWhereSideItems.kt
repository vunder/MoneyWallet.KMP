package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

class SyncFilterWhereSideItems : ArrayList<SyncFilterWhereSideItem>() {
    /**
     * Filter's schema
     */
    @Exclude
    var schema: SyncSet? = null

    /**
     * Since we don't serializer the reference to the schema, this method will reaffect the correct schema
     */
    fun ensureFilters(schema: SyncSet) {
        this.schema = schema

        this.forEach { it.ensureFilterWhereSideItem(schema)}
    }
}
