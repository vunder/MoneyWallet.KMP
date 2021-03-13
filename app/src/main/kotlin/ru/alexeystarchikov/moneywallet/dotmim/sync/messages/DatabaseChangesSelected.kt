package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.SerializedName

data class DatabaseChangesSelected(
        @SerializedName("tcs")
        var tableChangesSelected: List<TableChangesSelected> = ArrayList()
)
