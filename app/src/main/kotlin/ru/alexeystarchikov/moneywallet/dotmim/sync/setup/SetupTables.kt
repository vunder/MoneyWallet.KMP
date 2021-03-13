package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import com.google.gson.annotations.SerializedName

/**
 * Represents a list of tables to be added to the sync process
 */
data class SetupTables(
        @SerializedName("c")
        var innerCollection: List<SetupTable> = ArrayList()
)
