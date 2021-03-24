package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

data class DatabaseChangesSelected(
        @SerializedName("tcs")
        var tableChangesSelected: ArrayList<TableChangesSelected> = ArrayList()
) {
    @Exclude
    val totalChangesSelected
        get() = this.tableChangesSelected.sumBy { t -> t.totalChanges }
}
