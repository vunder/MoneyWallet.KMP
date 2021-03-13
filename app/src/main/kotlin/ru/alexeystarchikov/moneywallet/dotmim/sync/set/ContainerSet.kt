package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class ContainerSet(
        @SerializedName("t")
        var tables: List<ContainerTable>
)
