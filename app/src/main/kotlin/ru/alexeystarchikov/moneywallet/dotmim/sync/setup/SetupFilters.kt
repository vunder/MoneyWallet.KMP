package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import com.google.gson.annotations.SerializedName

data class SetupFilters(
        @SerializedName("c")
        var innerCollection: List<SetupFilter> = ArrayList()
)
