package ru.alexeystarchikov.moneywallet.dataImport.application

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import java.math.BigDecimal
import kotlin.uuid.Uuid

class ImportDataResolver private constructor(
    private val accounts: List<Account>,
    private val categories: MutableList<Category>,
) {
    fun resolveAccountId(name: String?): Uuid? =
        name?.let { accounts.find { it.name.contains(name, true) }?.id }

    fun resolveCategoryId(name: String?, amount: BigDecimal, database: MoneyWalletDatabase): Uuid? {
        if (name.isNullOrBlank())
            return null

        val parts = name.split(":").filter { it.isNotBlank() }.toTypedArray()
        var parentId: Uuid? = null
        var category: Category?
        for (i in parts.indices) {
            category = categories.find { it.parentId == parentId && it.name.equals(parts[i], true) }
            if (category == null) {
                category = Category(parts[i], amount > BigDecimal.ZERO)
                category.parentId = parentId
                category.fullName = parts.copyOfRange(0, i + 1).joinToString(":")
                database.categoryDao.add(category)
                categories.add(category)
            }
            parentId = category.id
        }
        return parentId
    }

    companion object {
        suspend fun create(database: MoneyWalletDatabase): ImportDataResolver = ImportDataResolver(
            accounts = database.accountRepo.all.first(),
            categories = database.categoryRepo.all.first().toMutableList()
        )
    }
}