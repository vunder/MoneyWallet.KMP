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

    operator fun get(columnName: String): SyncColumn {
        return this.first { it.columnName == columnName }
    }

    fun ensureColumns(table: SyncTable) {
        this.table = table
    }
}
