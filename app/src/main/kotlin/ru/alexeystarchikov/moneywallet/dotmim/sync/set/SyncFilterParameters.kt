package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncFilterParameters(
        @SerializedName("c")
        var innerCollection: List<SyncFilterParameter> = ArrayList()
)
