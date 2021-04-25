package ru.alexeystarchikov.moneywallet.dotmim.sync.parameter

import kotlinx.serialization.Polymorphic
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SyncParameter(
        @SerialName("pn")
        var name: String,

        @SerialName("v")
        var value: @Polymorphic Any
)
