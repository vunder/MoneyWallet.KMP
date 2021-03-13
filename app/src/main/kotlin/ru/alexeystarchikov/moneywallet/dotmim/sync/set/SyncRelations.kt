package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncRelations(
        @SerializedName("c")
        var innerCollection: List<SyncRelation> = ArrayList()
)
