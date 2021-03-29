package ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations

import com.google.gson.annotations.JsonAdapter
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumByNameAdapter
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumWithValue

@JsonAdapter(EnumByNameAdapter::class)
enum class SyncWay(override val value: Int) : EnumWithValue {
    /// <summary>
    /// No sync engaged
    /// </summary>
    None(0),

    /// <summary>
    /// Sync is selecting then downloading changes from server
    /// </summary>
    Download(1),

    /// <summary>
    /// Sync is selecting then uploading changes from client
    /// </summary>
    Upload(2)
}
