package ru.alexeystarchikov.moneywallet.helpers

import ru.alexeystarchikov.moneywallet.models.Category
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class BudgetBalanceHelperUnitTest {
    @Test
    fun `categoriesFilter should select all expense categories when no categories set`() {
        assertEquals(
            "SELECT CategoryID FROM Category WHERE IsIncome=0",
            BudgetBalanceHelper.categoriesFilter(emptyList())
        )
    }

    @Test
    fun `categoriesFilter should list selected categories`() {
        val id = Uuid.parse("00112233-4455-6677-8899-aabbccddeeff")

        assertEquals(
            "unhex('00112233445566778899aabbccddeeff')",
            BudgetBalanceHelper.categoriesFilter(listOf(Category(id = id)))
        )
    }
}
