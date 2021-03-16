package ru.alexeystarchikov.moneywallet.dotmim.sync.scopes

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude
import java.util.*

/**
 * Mapping sur la table ScopeInfo
 */
data class ScopeInfo(
        /**
         * Scope name. Shared by all clients and the server
         */
        @SerializedName("n")
        var name: String,

        /**
         * Id of the scope owner
         */
        @SerializedName("id")
        var id: UUID,

        /**
         * Gets or Sets if the current provider is newly created one in database.
         * If new, we will override timestamp for first synchronisation to be sure to get all datas from server
         */
        @SerializedName("in")
        var isNewScope: Boolean,

        /**
         * Gets or Sets the schema version
         */
        @SerializedName("v")
        var version: String,

        /**
         * Gets or Sets the last timestamp a sync has occured. This timestamp is set just 'before' sync start.
         */
        @SerializedName("lst")
        var lastSyncTimestamp: Long?,

        /**
         * Gets or Sets the last server timestamp a sync has occured for this scope client.
         */
        @SerializedName("lsst")
        var lastServerSyncTimestamp: Long?,

        /**
         * Gets or Sets the last datetime when a sync has successfully ended.
         */
        @Exclude
        val lastSync: Long? = null,

        /**
         * Scope schema. stored locally on the client
         */
        @Exclude
        var schema: SyncSet? = null,

        /**
         * Setup. stored locally on the client
         */
        @Exclude
        var setup: SyncSetup? = null,

        /**
         * Gets or Sets the last duration a sync has occured.
         */
        @Exclude
        val lastSyncDuration: Long = 0
)
