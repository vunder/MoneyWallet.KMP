package ru.alexeystarchikov.moneywallet.dotmim.sync.set

class SyncColumns : ArrayList<SyncColumn>() {
    operator fun get(columnName: String): SyncColumn {
        return this.first { it.columnName == columnName }
    }
}
