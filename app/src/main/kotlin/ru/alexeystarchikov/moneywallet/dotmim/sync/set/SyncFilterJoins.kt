package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncFilterJoins(
        @SerializedName("c")
        var innerCollection: List<SyncFilterJoin> = ArrayList()
)
