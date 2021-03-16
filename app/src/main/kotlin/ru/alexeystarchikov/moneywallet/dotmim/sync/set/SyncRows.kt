package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

class SyncRows() : ArrayList<SyncRow>() {
    @Exclude
    var table: SyncTable? = null

    constructor(table: SyncTable) : this() {
        this.table = table
    }

    fun ensureRows(table: SyncTable) {
        this.table = table
        this.forEach { it.table = table }
    }
}
