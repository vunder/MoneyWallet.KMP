package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.helpers.ParentTree
import kotlin.uuid.Uuid

@Immutable
interface ReceiverUiModel {
    val id: Uuid
    val name: String

    /** Name with all parents, e.g. `Mall:Shop` */
    val fullName: String

    data class SimpleReceiverUiModel(
        override val id: Uuid,
        override val name: String,
        override val fullName: String = name,
        val parentId: Uuid? = null,
        val level: Int = 0
    ) : ReceiverUiModel

    data class KmDistancedReceiverUiModel(
        override val id: Uuid,
        override val name: String,
        val value: Double,
        override val fullName: String = name
    ) : ReceiverUiModel

    data class MDistancedReceiverUiModel(
        override val id: Uuid,
        override val name: String,
        val value: Int,
        override val fullName: String = name
    ) : ReceiverUiModel
}

/** Depth in the receivers tree, 0 for a root and for receivers shown outside of the tree */
val ReceiverUiModel.treeLevel: Int
    get() = (this as? ReceiverUiModel.SimpleReceiverUiModel)?.level ?: 0

/** Receivers that can be a parent of the receiver [id]: everything except itself and its descendants */
fun List<ReceiverUiModel>.possibleParentsOf(id: Uuid?): List<ReceiverUiModel.SimpleReceiverUiModel> {
    val receivers = filterIsInstance<ReceiverUiModel.SimpleReceiverUiModel>()
    if (id == null) return receivers
    val branch = ParentTree(receivers, { it.id }, { it.parentId }).branchIds(id)
    return receivers.filter { it.id !in branch }
}
