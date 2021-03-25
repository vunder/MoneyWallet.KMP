package ru.alexeystarchikov.moneywallet.dotmim.sync.messages

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

data class DatabaseChangesSelected(
        @SerializedName("tcs")
        var tableChangesSelected: ArrayList<TableChangesSelected> = ArrayList()
) {
    /**
     * Gets the total number of changes that are to be applied during the synchronization session.
     */
    @Exclude
    val totalChangesSelected: Int
        get() = this.tableChangesSelected.sumBy { it.totalChanges }

    /**
     * Gets the total number of deletes that are to be applied during the synchronization session.
     */
    @Exclude
    val totalChangesSelectedDeletes: Int
        get() = this.tableChangesSelected.sumBy { it.deletes }

    /**
     * Gets the total number of updates OR inserts that are to be applied during the synchronization session.
     */
    @Exclude
    val totalChangesSelectedUpdates
        get() = this.tableChangesSelected.sumBy { it.upserts }

    override fun toString(): String =
            "${this.totalChangesSelected} changes selected for ${this.tableChangesSelected.size} tables"
}
