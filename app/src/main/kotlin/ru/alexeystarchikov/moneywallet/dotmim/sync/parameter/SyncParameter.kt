package ru.alexeystarchikov.moneywallet.dotmim.sync.parameter

import com.google.gson.annotations.SerializedName

data class SyncParameter(
        @SerializedName("pn")
        var name: String,

        @SerializedName("v")
        var value: Any
)
