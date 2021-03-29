package ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations

import com.google.gson.annotations.JsonAdapter
import ru.alexeystarchikov.moneywallet.synchronization.data.EnumByNameAdapter

@JsonAdapter(EnumByNameAdapter::class)
enum class SyncType {
    /// <summary>
    /// Normal synchronization
    /// </summary>
    Normal,
    /// <summary>
    /// Reinitialize the whole sync database, applying all rows from the server to the client
    /// </summary>
    Reinitialize,
    /// <summary>
    /// Reinitialize the whole sync database, applying all rows from the server to the client, after trying a client upload
    /// </summary>
    ReinitializeWithUpload
}
