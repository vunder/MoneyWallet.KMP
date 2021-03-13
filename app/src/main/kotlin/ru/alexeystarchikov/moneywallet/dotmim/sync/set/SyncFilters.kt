package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncFilters(
        @SerializedName("c")
        var innerCollection: List<SyncFilter> = ArrayList()
)
