package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import com.google.gson.annotations.SerializedName

data class SetupColumns(
        @SerializedName("c")
        var innerCollection: List<String> = ArrayList()
)
