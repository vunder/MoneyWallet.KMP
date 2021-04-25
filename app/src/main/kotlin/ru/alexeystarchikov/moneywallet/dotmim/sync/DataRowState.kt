package ru.alexeystarchikov.moneywallet.dotmim.sync

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumByValueSerializer
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumWithValue

class DataRowStateSerializer : EnumByValueSerializer<DataRowState>()

@Serializable(with = DataRowStateSerializer::class)
enum class DataRowState(override val value: Int) : EnumWithValue {
    Detached(1),
    Unchanged(2),
    Added(4),
    Deleted(8),
    Modified(16)
}
