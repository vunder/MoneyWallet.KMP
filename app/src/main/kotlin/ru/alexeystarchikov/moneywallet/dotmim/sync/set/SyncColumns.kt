package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

class SyncColumns() : ArrayList<SyncColumn>() {
    /**
     * Column's schema
     */
    @Exclude
    var table: SyncTable? = null

    constructor(table: SyncTable) : this() {
        this.table = table
    }

    fun ensureColumns(table: SyncTable) {
        this.table = table
    }

    /**
     * Get a Column by its name
     */
    operator fun get(columnName: String): SyncColumn? =
            this.firstOrNull { c -> c.columnName.equals(columnName, true) }

    override fun clear() {
        //this.forEach { it.clear() }
        super.clear()
    }
}
