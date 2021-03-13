package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import com.google.gson.annotations.SerializedName

data class SetupFilterJoin(
        @SerializedName("je")
        var joinEnum: Join,

        @SerializedName("tn")
        var tableName: String,

        @SerializedName("ltn")
        var leftTableName: String,

        @SerializedName("lcn")
        var leftColumnName: String,

        @SerializedName("rtn")
        var rightTableName: String,

        @SerializedName("rcn")
        var rightColumnName: String
)
