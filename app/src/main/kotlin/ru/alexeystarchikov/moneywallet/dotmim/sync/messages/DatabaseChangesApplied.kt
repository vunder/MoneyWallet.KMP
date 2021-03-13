package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.SerializedName

data class DatabaseChangesApplied(
        /**
         * Get the view to be applied
         */
        @SerializedName("tca")
        var tableChangesApplied: List<TableChangesApplied> = ArrayList()
)
