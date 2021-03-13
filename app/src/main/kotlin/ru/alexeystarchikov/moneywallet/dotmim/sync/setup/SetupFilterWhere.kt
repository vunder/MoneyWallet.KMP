package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import com.google.gson.annotations.SerializedName

data class SetupFilterWhere(
        @SerializedName("tn")
        var tableName: String,

        @SerializedName("sn")
        var schemaName: String,

        @SerializedName("cn")
        var columnName: String,

        @SerializedName("pn")
        var parameterName: String
)
