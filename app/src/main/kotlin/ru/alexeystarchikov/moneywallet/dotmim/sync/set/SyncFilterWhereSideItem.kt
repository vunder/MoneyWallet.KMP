package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncFilterWhereSideItem(
        @SerializedName("c")
        var columnName: String,

        @SerializedName("t")
        var tableName: String,

        @SerializedName("s")
        var schemaName: String,

        @SerializedName("p")
        var parameterName: String
)
