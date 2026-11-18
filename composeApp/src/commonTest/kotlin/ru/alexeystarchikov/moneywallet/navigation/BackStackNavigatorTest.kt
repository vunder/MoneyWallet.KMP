package ru.alexeystarchikov.moneywallet.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackStackNavigatorTest {
    private data object Home
    private data class Details(val id: Int)
    private data object Edit
    private data object Dialog

    private val backStack = mutableListOf<Any>(Home)
    private val navigator = BackStackNavigator(backStack)

    @Test
    fun `navigate pushes the route`() {
        navigator.navigate(Details(1))

        assertEquals(listOf(Home, Details(1)), backStack)
    }

    @Test
    fun `pop removes the top route`() {
        navigator.navigate(Details(1))

        assertTrue(navigator.popBackStack())
        assertEquals(listOf<Any>(Home), backStack)
    }

    @Test
    fun `navigate up removes the top route`() {
        navigator.navigate(Details(1))

        assertTrue(navigator.navigateUp())
        assertEquals(listOf<Any>(Home), backStack)
    }

    @Test
    fun `pop and navigate up keep the last route`() {
        assertFalse(navigator.popBackStack())
        assertFalse(navigator.navigateUp())
        assertEquals(listOf<Any>(Home), backStack)
    }

    @Test
    fun `pop back to a route keeps it`() {
        listOf(Details(1), Edit, Dialog).forEach(navigator::navigate)

        assertTrue(navigator.popBackStack(Details::class, inclusive = false))
        assertEquals(listOf(Home, Details(1)), backStack)
    }

    @Test
    fun `pop back to a route inclusive removes it`() {
        listOf(Details(1), Edit, Dialog).forEach(navigator::navigate)

        assertTrue(navigator.popBackStack(Details::class, inclusive = true))
        assertEquals(listOf<Any>(Home), backStack)
    }

    @Test
    fun `pop back to the topmost matching route`() {
        listOf(Details(1), Edit, Details(2), Dialog).forEach(navigator::navigate)

        navigator.popBackStack(Details::class, inclusive = false)

        assertEquals(listOf(Home, Details(1), Edit, Details(2)), backStack)
    }

    @Test
    fun `pop back to a missing route does nothing`() {
        navigator.navigate(Edit)

        assertFalse(navigator.popBackStack(Details::class, inclusive = false))
        assertEquals(listOf(Home, Edit), backStack)
    }

    @Test
    fun `pop back that would empty the stack does nothing`() {
        navigator.navigate(Edit)

        assertFalse(navigator.popBackStack(Home::class, inclusive = true))
        assertEquals(listOf(Home, Edit), backStack)
    }

    @Test
    fun `navigate with pop up to replaces everything above the route`() {
        listOf(Details(1), Edit).forEach(navigator::navigate)

        navigator.navigate(Dialog, popUpTo = Details::class)

        assertEquals(listOf(Home, Details(1), Dialog), backStack)
    }

    @Test
    fun `navigate with inclusive pop up to replaces the route too`() {
        listOf(Details(1), Edit).forEach(navigator::navigate)

        navigator.navigate(Dialog, popUpTo = Details::class, inclusive = true)

        assertEquals(listOf(Home, Dialog), backStack)
    }

    @Test
    fun `navigate with pop up to a missing route just pushes`() {
        navigator.navigate(Edit)

        navigator.navigate(Dialog, popUpTo = Details::class)

        assertEquals(listOf(Home, Edit, Dialog), backStack)
    }
}
