package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.ColumnInfo
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.SyncModel
import kotlin.uuid.Uuid

data class ReceiverWithLevel(
    @ColumnInfo(name = "ReceiverID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @ColumnInfo(name = "ParentReceiverReceiverID")
    var parentId: Uuid? = null,

    @ColumnInfo(name = "Level")
    var level: Int = -1
) : SyncModel()


/** Receivers with the given [ids] together with all their parents. The order is kept. */
fun List<ReceiverWithLevel>.withParents(ids: Iterable<Uuid>): List<ReceiverWithLevel> {
    val byId = associateBy { it.id }
    val visible = mutableSetOf<Uuid>()
    for (id in ids) {
        var current = byId[id]
        while (current != null && visible.add(current.id))
            current = byId[current.parentId]
    }
    return filter { it.id in visible }
}
