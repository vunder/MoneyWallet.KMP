package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import ru.alexeystarchikov.moneywallet.dotmim.sync.DataRowState
import ru.alexeystarchikov.moneywallet.dotmim.sync.PrimitiveSerializer
import java.util.*

@Serializable
class SyncRow(@Transient val length: Int = 0) {
    private var buffer: Array<@Serializable(with = PrimitiveSerializer::class) Any?> =
        Array(length) {}

    lateinit var table: SyncTable
    lateinit var rowState: DataRowState

    //    val length: Int
//        get() = buffer.size

    constructor(
        table: SyncTable,
        row: Array<Any?>,
        state: DataRowState = DataRowState.Unchanged
    ) : this(0) {
        buffer = row
        this.table = table
        this.rowState = state
    }

    operator fun get(columnName: String): Any? {
        val column = table.columns!![columnName]
        val index = table.columns!!.indexOf(column)
        return this[index]
    }

    /**
     * Get the value in the array that correspond to the SchemaColumn instance given
     */
    operator fun get(column: SyncColumn): Any? =
        this[column.columnName]

    operator fun set(columnName: String, value: Any?) {
        val column = table.columns!![columnName]
        val index = table.columns!!.indexOf(column)
        this[index] = value
    }

    operator fun get(index: Int): Any? {
        return buffer[index]
    }

    operator fun set(index: Int, value: Any?) {
        buffer[index] = value
    }

    fun toArray(): Array<Any?> {
        val array = Array<Any?>(this.length + 1) {}
        System.arraycopy(this.buffer, 0, array, 1, this.length)
        array[0] = this.rowState.value
        return array
    }

    fun clear() {
        Arrays.fill(buffer, null)
        //this.table = null
    }
}
