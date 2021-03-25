package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class ContainerSet(
        @SerializedName("t")
        var tables: ArrayList<ContainerTable> = ArrayList()
) {
    fun clear() {
        this.tables.forEach { t -> t.clear() }
        tables.clear()
    }
}
