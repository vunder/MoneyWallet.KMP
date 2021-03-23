package ru.alexeystarchikov.moneywallet.dotmim.sync.batch

import com.google.gson.GsonBuilder
import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.MissingFileException
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude
import java.io.File
import java.io.FileReader

/**
 * Info about a BatchPart
 * Will be serialized in the BatchInfo file
 */
class BatchPartInfo {
    @SerializedName("file")
    var fileName: String = ""

    @SerializedName("index")
    var index: Int = 0

    @SerializedName("last")
    var isLastBatch: Boolean = false

    /**
     * Tables contained in the SyncSet (serialiazed or not)
     */
    @SerializedName("tables")
    var tables: List<BatchPartTableInfo>? = null

    /**
     * Tables contained rows count
     */
    @SerializedName("rc")
    var rowsCount: Int = 0

    /**
     * Get a SyncSet corresponding to this batch part info
     */
    @Exclude
    var data: SyncSet? = null

    /**
     * Loads the batch file and import the rows in a SyncSet instance
     */
    fun loadBatch(sanitizedSchema: SyncSet, directoryFullPath: String, orchestrator: BaseOrchestrator? = null) {
        if (this.data == null)
            return

        if (this.fileName.isBlank())
            return

        // Clone the schema to get a unique instance
        val set = sanitizedSchema.clone()

        // Get a Batch part, and deserialise the file into a the BatchPartInfo Set property
        val data = deserialize(this.fileName, directoryFullPath, orchestrator)

        // Import data in a typed Set
        set.importContainerSet(data, true)

        this.data = set
    }

    /**
     * Delete the SyncSet affiliated with the BatchPart, if exists.
     */
    fun clear() {
//        this.data?.dispose()
        this.data = null
    }

    companion object {
        fun deserialize(fileName: String, directoryFullPath: String, orchestrator: BaseOrchestrator? = null): ContainerSet {
            val file = File(directoryFullPath, fileName)
            //val fullPath = Path.Combine(directoryFullPath, fileName)

            if (!file.exists())
                throw MissingFileException(file.absolutePath)

            //var jsonConverter = new Utf8JsonConverter<ContainerSet>()

            var set: ContainerSet? = null

//            if (orchestrator != null)
//            {
//                val interceptorArgs = new DeserializingSetArgs(orchestrator.GetContext(), fs, fileName, directoryFullPath)
//                await orchestrator.InterceptAsync(interceptorArgs, default)
//                set = interceptorArgs.Result
//            }

            if (set == null)
                set = GsonBuilder().create().fromJson(FileReader(file), ContainerSet::class.java)

            return set!!
        }
    }
}
