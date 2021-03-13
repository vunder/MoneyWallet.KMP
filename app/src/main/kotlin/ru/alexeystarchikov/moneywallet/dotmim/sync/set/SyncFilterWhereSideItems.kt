package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncFilterWhereSideItems(
        @SerializedName("c")
        var innerCollection: List<SyncFilterWhereSideItem> = ArrayList()
)
