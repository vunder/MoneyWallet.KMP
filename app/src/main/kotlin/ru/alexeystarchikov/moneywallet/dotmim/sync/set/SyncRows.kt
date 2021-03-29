package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import ru.alexeystarchikov.moneywallet.dotmim.sync.DataRowState
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncTypeConverter
import ru.alexeystarchikov.moneywallet.synchronization.data.Exclude

class SyncRows() : ArrayList<SyncRow>() {
    @Exclude
    var table: SyncTable? = null

    private var rows = ArrayList<SyncRow>()

    constructor(table: SyncTable) : this() {
        this.table = table
    }

    fun ensureRows(table: SyncTable) {
        this.table = table
        this.forEach { it.table = table }
    }

    /**
     * Import a containerTable
     */
    fun importContainerTable(containerTable: ContainerTable, checkType: Boolean) {
        for (row in containerTable.rows!!) {
            val length = table!!.columns!!.size
            val itemArray = Array<Any?>(length) {}

            if (!checkType) {
//                Array.Copy(row, 1, itemArray, 0, length);
                for (i in 0 until length)
                    itemArray[i + 1] = row[i]
            } else {
                // Get only writable columns
                val columns = table!!.getMutableColumnsWithPrimaryKeys()

                for (col in columns) {
                    val value = row[col.ordinal + 1]
                    val colDataType = col.getDataType()

                    if (value == null)
                        itemArray[col.ordinal] = null
                    else if (value::class.java != colDataType)
                        itemArray[col.ordinal] = SyncTypeConverter.tryConvertTo(value, col.getDataType())
                    else
                        itemArray[col.ordinal] = value
                }
            }

            //Array.Copy(row, 1, itemArray, 0, length);
            val state = DataRowState.values().first { it.value == row[0] as Int }

            val schemaRow = SyncRow(this.table!!, itemArray, state)
            this.rows.add(schemaRow)
        }
    }

    /**
     * Gets the inner rows for serialization
     */
    fun exportToContainerTable(): List<Array<Any?>> =
            this.rows.map { row -> row.toArray() }

    override fun clear() {
        this.forEach { it.clear() }
        super.clear()
    }
}
