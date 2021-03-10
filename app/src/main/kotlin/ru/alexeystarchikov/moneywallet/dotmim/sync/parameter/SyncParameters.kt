package ru.alexeystarchikov.moneywallet.dotmim.sync.parameter

import com.google.gson.annotations.SerializedName

data class SyncParameters(
        @SerializedName("c")
        val innerCollection: List<SyncParameter> = ArrayList()
)
