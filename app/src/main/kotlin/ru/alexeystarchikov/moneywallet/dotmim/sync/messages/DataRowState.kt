package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.JsonAdapter
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumByValueAdapter
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumWithValue

@JsonAdapter(EnumByValueAdapter::class)
enum class DataRowState(override val value: Int) : EnumWithValue {
    Detached(1),
    Unchanged(2),
    Added(4),
    Deleted(8),
    Modified(16)
}
