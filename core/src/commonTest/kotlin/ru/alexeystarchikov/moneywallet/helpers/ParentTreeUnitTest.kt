package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ParentTreeUnitTest {
    private class Node(val name: String, val parentId: Uuid? = null, val id: Uuid = Uuid.random()) {
        override fun toString() = name
    }

    private val mall = Node("Mall")
    private val shop = Node("Shop", mall.id)
    private val desk = Node("Desk", shop.id)
    private val cafe = Node("Cafe", mall.id)
    private val zoo = Node("Zoo")

    /** Children go before their parents: the tree doesn't depend on the order */
    private val nodes = listOf(desk, cafe, shop, zoo, mall)
    private val tree = treeOf(nodes)

    private fun treeOf(nodes: List<Node>) = ParentTree(nodes, { it.id }, { it.parentId })

    @Test
    fun ancestorsGoFromTheNearestToTheRoot() = assertEquals(listOf(shop, mall), tree.ancestorsOf(desk.id))

    @Test
    fun rootAndUnknownItemHaveNoAncestors() {
        assertEquals(emptyList(), tree.ancestorsOf(mall.id))
        assertEquals(emptyList(), tree.ancestorsOf(Uuid.random()))
    }

    @Test
    fun itemWithMissingParentHasNoAncestors() {
        val orphan = Node("Orphan", Uuid.random())
        assertEquals(emptyList(), treeOf(listOf(orphan)).ancestorsOf(orphan.id))
    }

    @Test
    fun branchIsItemWithAllDescendants() {
        assertEquals(setOf(mall.id, shop.id, cafe.id, desk.id), tree.branchIds(mall.id))
        assertEquals(setOf(shop.id, desk.id), tree.branchIds(shop.id))
        assertEquals(setOf(zoo.id), tree.branchIds(zoo.id))
    }

    @Test
    fun itemIsInItsOwnBranchAndInBranchesOfItsAncestors() {
        assertTrue(tree.isInBranch(shop.id, shop.id))
        assertTrue(tree.isInBranch(desk.id, mall.id))
        assertFalse(tree.isInBranch(mall.id, desk.id))
        assertFalse(tree.isInBranch(cafe.id, shop.id))
    }

    @Test
    fun ancestorsAreAddedOnceAndOrderIsKept() {
        assertEquals(listOf(desk, cafe, shop, mall), tree.withAncestors(listOf(cafe.id, desk.id)))
        assertEquals(emptyList(), tree.withAncestors(emptyList()))
        assertEquals(emptyList(), tree.withAncestors(listOf(Uuid.random())))
    }

    @Test
    fun cycleDoesNotHangTheTree() {
        val firstId = Uuid.random()
        val second = Node("Second", firstId)
        val first = Node("First", second.id, firstId)
        val cycle = treeOf(listOf(first, second))

        assertEquals(listOf(second), cycle.ancestorsOf(first.id))
        assertEquals(setOf(first.id, second.id), cycle.branchIds(first.id))
        assertEquals(listOf(first, second), cycle.withAncestors(listOf(first.id)))
    }
}
