package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion

data class SyncSetup(
        /**
         * Gets or Sets the tables involved in the sync
         */
        @SerializedName("tbls")
        var tables: SetupTables = SetupTables(),

        /**
         * Gets or Sets the filters involved in the sync
         */
        @SerializedName("fils")
        var filters: SetupFilters = SetupFilters(),

        /**
         * Specify a prefix for naming stored procedure. Default is empty string
         */
        @SerializedName("spp")
        var storedProceduresPrefix: String = "",

        /**
         * Specify a suffix for naming stored procedures. Default is empty string
         */
        @SerializedName("sps")
        var storedProceduresSuffix: String = "",

        /**
         *  Specify a prefix for naming stored procedure. Default is empty string
         */
        @SerializedName("tf")
        var triggersPrefix: String = "",

        /**
         * Specify a suffix for naming stored procedures. Default is empty string
         */
        @SerializedName("ts")
        var triggersSuffix: String = "",

        /**
         * Specify a prefix for naming tracking tables. Default is empty string
         */
        @SerializedName("ttp")
        var trackingTablesPrefix: String = "",

        /**
         * Specify a suffix for naming tracking tables.
         */
        @SerializedName("tts")
        var trackingTablesSuffix: String = "",

        /**
         * Gets or Sets the current Setup version.
         */
        @SerializedName("v")
        var version: String = SyncVersion.current
)
