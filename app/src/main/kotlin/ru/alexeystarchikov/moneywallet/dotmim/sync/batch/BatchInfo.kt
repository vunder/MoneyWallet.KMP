package ru.alexeystarchikov.moneywallet.dotmim.sync.batch

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.DbSyncAdapter
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.ArrayList

/**
 * Represents a Batch, containing a full or serialized change set
 */
class BatchInfo() {
    /**
     * Internally setting schema
     */
    @Exclude
    var sanitizedSchema: SyncSet = SyncSet()

    /**
     * Is the batch parts are in memory
     * If true, only one BPI
     * If false, several serialized BPI
     */
    @Exclude
    var inMemory: Boolean = false

    /**
     * If in memory, return the in memory Dm
     */
    @Exclude
    var inMemoryData: SyncSet? = null

    /**
     * Gets or Sets directory name
     */
    @SerializedName("dirname")
    var directoryName: String = ""

    /**
     * Gets or sets directory root
     */
    @SerializedName("dir")
    var directoryRoot: String = ""

    /**
     * Gets or sets server timestamp
     */
    @SerializedName("ts")
    var timestamp: Long = 0

    /**
     * List of batch parts if not in memory
     */
    @SerializedName("parts")
    var batchPartsInfo: List<BatchPartInfo>? = null

    /**
     * Gets or Sets the rows count contained in the batch info
     */
    @SerializedName("count")
    var rowsCount: Int = 0

    /**
     * Create a new BatchInfo, containing all BatchPartInfo
     */
    constructor(inMemory: Boolean, inSchema: SyncSet, rootDirectory: String = "", directoryName: String = ""):this() {
        this.inMemory = inMemory

        // We need to create a change table set, containing table with columns not readonly
        for (table in inSchema.tables)
            DbSyncAdapter.createChangesTable(inSchema.tables[table.tableName, table.schemaName]!!, this.sanitizedSchema)

        // If not in memory, generate a directory name and initialize batch parts list
        if (!this.inMemory)
        {
            this.directoryRoot = rootDirectory
            this.batchPartsInfo = ArrayList()
            this.directoryName = if(directoryName.isNotBlank())
                SimpleDateFormat("yyyy_MM_dd_ss", Locale.getDefault()).format(Calendar.getInstance(Locale.getDefault()).time)
            else
                directoryName
        }
    }
}
