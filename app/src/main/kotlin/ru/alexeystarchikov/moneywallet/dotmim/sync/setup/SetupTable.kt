package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncDirection

data class SetupTable(
        /**
         *  Gets or Sets the table name
         */
        @SerializedName("tn")
        var tableName: String,

        /**
         *  Gets or Sets the schema name
         */
        @SerializedName("sn")
        var schemaName: String,

        /**
         * Gets or Sets the table columns collection
         */
        @SerializedName("cols")
        var columns: SetupColumns,

        /**
         * Gets or Sets the Sync direction (may be Bidirectional, DownloadOnly, UploadOnly)
         * Default is @see SyncDirection.Bidirectional
         */
        @SerializedName("sd")
        var syncDirection: SyncDirection = SyncDirection.Bidirectional
)
