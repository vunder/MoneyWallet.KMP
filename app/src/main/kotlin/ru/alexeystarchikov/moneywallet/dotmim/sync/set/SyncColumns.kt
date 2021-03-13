package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncColumns(
        @SerializedName("c")
        var innerCollection: List<SyncColumn> = ArrayList()
)
