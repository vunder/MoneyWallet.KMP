package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.synchronization.data.EnumWithValue

enum class DataRowState(override val value: Int) : EnumWithValue {
    Detached(1),
    Unchanged(2),
    Added(4),
    Deleted(8),
    Modified(16)
}
