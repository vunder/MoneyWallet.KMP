package ru.alexeystarchikov.moneywallet.dotmim.sync.batch

import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.dotmim.sync.MissingFileException
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import java.io.File
import java.io.FileReader
import java.io.FileWriter

/**
 * Info about a BatchPart
 * Will be serialized in the BatchInfo file
 */
@Serializable
class BatchPartInfo {
    @SerialName("file")
    var fileName: String = ""

    @SerialName("index")
    var index: Int = 0

    @SerialName("last")
    var isLastBatch: Boolean = false

    /**
     * Tables contained in the SyncSet (serialiazed or not)
     */
    @SerialName("tables")
    var tables: List<BatchPartTableInfo>? = null

    /**
     * Tables contained rows count
     */
    @SerialName("rc")
    var rowsCount: Int = 0

    /**
     * Get a SyncSet corresponding to this batch part info
     */
    @Transient
    var data: SyncSet? = null

    /**
     * Gets or Sets the serialized type
     */
    @Transient
    var serializedType: Class<*>? = null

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
        /**
         * Serialize a container set instance
         */
        fun serialize(set: ContainerSet?, fileName: String, directoryFullPath: String, orchestrator: BaseOrchestrator? = null) {
            if (set == null)
                return

            val dir = File(directoryFullPath)

            if (!dir.exists())
                dir.mkdir()

            val file = File(directoryFullPath, fileName)

//            byte[] serializedBytes = null;

//            if (orchestrator != null)
//            {
//                var interceptorArgs = new SerializingSetArgs(orchestrator.GetContext(), set, fileName, directoryFullPath);
//                await orchestrator.InterceptAsync(interceptorArgs, default);
//                serializedBytes = interceptorArgs.Result;
//            }

//            if (serializedBytes == null)
//                serializedBytes = await jsonConverter.SerializeAsync(set);
//
//
//            f.Write(serializedBytes, 0, serializedBytes.Length);

            FileWriter(file).use {
                val json = Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                }
                it.write(json.encodeToString(set))
                it.flush()
            }
        }

        fun deserialize(fileName: String, directoryFullPath: String, orchestrator: BaseOrchestrator? = null): ContainerSet {
            if (fileName.isBlank())
                throw Exception("ArgumentNullException: fileName")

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

            if (set == null) {
                val json = Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                }
                set = json.decodeFromString(FileReader(file).readText())
            }

            return set!!
        }

        /**
         * Create a new BPI, and serialize the changeset if not in memory
         */
        internal fun createBatchPartInfo(batchIndex: Int, set: SyncSet?, fileName: String, directoryFullPath: String, isLastBatch: Boolean, orchestrator: BaseOrchestrator? = null): BatchPartInfo {
            val bpi: BatchPartInfo

            // Create a batch part
            // The batch part creation process will serialize the changesSet to the disk

            // Serialize the file !
            serialize(set?.getContainerSet(), fileName, directoryFullPath, orchestrator)

            bpi = BatchPartInfo().apply { this.fileName = fileName }

            bpi.index = batchIndex
            bpi.isLastBatch = isLastBatch

            // Even if the set is empty (serialized on disk), we should retain the tables names
            if (set != null) {
                bpi.tables = set.tables.map { t -> BatchPartTableInfo(t.tableName, t.schemaName, t.rows.size) }.toList()
                bpi.rowsCount = set.tables.sumBy { t -> t.rows.size }
            }

            return bpi
        }
    }

    /**
     * Boiler plate for backward compatibility with HttpMessageSendChangesResponse
     */
    @Serializable
    class ContainerSetBoilerPlate {
        /**
         * Gets the BatchParInfo send from the server
         */
        @SerialName("changes")
        var changes: ContainerSet? = null // BE CAREFUL : Order is coming from "HttpMessageSendChangesResponse"
    }
}
