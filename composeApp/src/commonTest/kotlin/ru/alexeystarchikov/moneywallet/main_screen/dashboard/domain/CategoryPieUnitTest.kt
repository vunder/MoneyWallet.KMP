package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryAmount
import ru.alexeystarchikov.moneywallet.models.Category
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class CategoryPieUnitTest {
    private fun cat(name: String, parent: Category? = null) = Category(id = Uuid.random(), name = name, parentId = parent?.id)
    private fun amt(c: Category?, v: Int) = CategoryAmount(c?.id, BigDecimal.fromInt(v))

    private val food = cat("Food")
    private val cafe = cat("Cafe", food)
    private val coffee = cat("Coffee", cafe)
    private val car = cat("Car")
    private val fun_ = cat("Fun")
    private val home = cat("Home")
    private val gifts = cat("Gifts")
    private val all = listOf(food, cafe, coffee, car, fun_, home, gifts)

    @Test
    fun subcategoriesRollUpToRoot() {
        val pie = CategoryPie.build(listOf(amt(food, -10), amt(cafe, -20), amt(coffee, -5)), all)
        assertEquals(listOf(CategoryPie.Slice.Category(food.id, "Food", BigDecimal.fromInt(35))), pie)
    }

    @Test
    fun uncategorisedGoesToOther() {
        val pie = CategoryPie.build(listOf(amt(car, -50), amt(null, -7)), all)
        assertEquals(listOf(CategoryPie.Slice.Category(car.id, "Car", BigDecimal.fromInt(50)), CategoryPie.Slice.Other(BigDecimal.fromInt(7))), pie)
    }

    @Test
    fun topFourThenOtherSortedByAmount() {
        val pie = CategoryPie.build(
            listOf(amt(food, -10), amt(car, -60), amt(fun_, -30), amt(home, -40), amt(gifts, -5), amt(null, -1)),
            all
        )
        assertEquals(listOf("Car", "Home", "Fun", "Food"), pie.filterIsInstance<CategoryPie.Slice.Category>().map { it.name })
        assertEquals(CategoryPie.Slice.Other(BigDecimal.fromInt(6)), pie.last())
        assertEquals(5, pie.size)
    }

    @Test
    fun nonExpenseNetIsDropped() {
        val pie = CategoryPie.build(listOf(amt(car, 20), amt(food, -3)), all)
        assertEquals(listOf(CategoryPie.Slice.Category(food.id, "Food", BigDecimal.fromInt(3))), pie)
    }

    @Test
    fun emptyWhenNoExpenses() = assertEquals(emptyList(), CategoryPie.build(emptyList(), all))
}
