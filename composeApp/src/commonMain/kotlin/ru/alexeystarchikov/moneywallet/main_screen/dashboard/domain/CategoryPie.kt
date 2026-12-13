package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryAmount
import ru.alexeystarchikov.moneywallet.models.Category as CategoryModel
import kotlin.uuid.Uuid

/** Dashboard categories pie (#81): expenses per root category, top [TOP] + "Other". */
object CategoryPie {
    const val TOP = 4

    sealed interface Slice {
        /** Positive expense amount. */
        val amount: BigDecimal

        data class Category(val id: Uuid, val name: String, override val amount: BigDecimal) : Slice
        data class Other(override val amount: BigDecimal) : Slice
    }

    /** [amounts]: signed per leaf category (expenses negative); [categories]: all, for the parent chain. */
    fun build(
        amounts: List<CategoryAmount>,
        categories: List<CategoryModel>
    ): List<Slice> {
        val byId = categories.associateBy { it.id }
        fun root(id: Uuid?): CategoryModel? {
            var c = id?.let(byId::get) ?: return null
            val seen = HashSet<Uuid>()
            while (seen.add(c.id)) c = c.parentId?.let(byId::get) ?: return c
            return c
        }

        val perRoot = LinkedHashMap<Uuid?, BigDecimal>()
        for (a in amounts) {
            val key = root(a.categoryId)?.id
            perRoot[key] = (perRoot[key] ?: BigDecimal.ZERO) + a.amount
        }
        var other = (perRoot.remove(null) ?: BigDecimal.ZERO).negate().coerceAtLeast(BigDecimal.ZERO)
        val ranked = perRoot.entries
            .map { (id, v) -> Slice.Category(id!!, byId.getValue(id).name, v.negate()) }
            .filter { it.amount > BigDecimal.ZERO }
            .sortedByDescending { it.amount }
        ranked.drop(TOP).forEach { other += it.amount }
        val slices: List<Slice> = ranked.take(TOP)
        return if (other > BigDecimal.ZERO) slices + Slice.Other(other) else slices
    }
}
