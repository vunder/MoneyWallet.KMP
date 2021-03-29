package ru.alexeystarchikov.moneywallet.dotmim.sync.scopes

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

/**
 * Mapping sur la table ScopeInfo
 */
data class ServerScopeInfo(
        /**
         * Scope name. Shared by all clients and the server
         */
        @SerializedName("n")
        var name: String,

        /**
         * Setup. stored locally
         */
        @SerializedName("s")
        var setup: SyncSetup,

        /**
         * Gets or Sets the schema version
         */
        @SerializedName("v")
        var version: String,

        /**
         * Gets or Sets the last timestamp a sync has occured. This timestamp is set just 'before' sync start.
         */
        @SerializedName("lst")
        var lastCleanupTimestamp: Long,

        /**
         * Scope schema. stored locally
         */
        @Exclude
        var schema: SyncSet? = null
)
