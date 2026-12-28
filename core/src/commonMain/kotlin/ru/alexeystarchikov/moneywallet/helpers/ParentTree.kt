package ru.alexeystarchikov.moneywallet.helpers

import kotlin.uuid.Uuid

/**
 * Parent–child hierarchy of [items]: receivers, categories or projects. The order of [items] doesn't matter.
 * An item with a missing parent is a root. Damaged data with a cycle is safe: every item is visited once.
 */
class ParentTree<T>(
    private val items: List<T>,
    private val id: (T) -> Uuid,
    private val parentId: (T) -> Uuid?
) {
    private val byId = items.associateBy(id)
    private val children by lazy { items.groupBy(parentId) }

    /** Ancestors of the item from its parent to the root, without the item itself */
    fun ancestorsOf(itemId: Uuid): List<T> {
        val visited = mutableSetOf(itemId)
        return generateSequence(parentOf(itemId)) { parentOf(id(it)) }
            .takeWhile { visited.add(id(it)) }
            .toList()
    }

    /** IDs of the item and all its descendants */
    fun branchIds(itemId: Uuid): Set<Uuid> {
        val branch = mutableSetOf(itemId)
        val queue = ArrayDeque(branch)
        while (queue.isNotEmpty())
            for (child in children[queue.removeFirst()].orEmpty())
                if (branch.add(id(child))) queue.add(id(child))
        return branch
    }

    /** Whether the item is [branchId] or one of its descendants */
    fun isInBranch(itemId: Uuid, branchId: Uuid): Boolean =
        itemId == branchId || ancestorsOf(itemId).any { id(it) == branchId }

    /** Items with the given [ids] together with all their ancestors. The order of the source list is kept. */
    fun withAncestors(ids: Iterable<Uuid>): List<T> {
        val visible = ids.flatMapTo(mutableSetOf()) { itemId -> ancestorsOf(itemId).map(id) + itemId }
        return items.filter { id(it) in visible }
    }

    private fun parentOf(itemId: Uuid): T? = byId[itemId]?.let(parentId)?.let(byId::get)
}
