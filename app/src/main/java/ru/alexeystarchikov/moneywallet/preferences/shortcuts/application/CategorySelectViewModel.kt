package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

@OptIn(FlowPreview::class)
@HiltViewModel
class CategorySelectViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
) : ViewModel() {
    private val _filterFlow = MutableStateFlow("")
    private val filter = _filterFlow.debounce(300).distinctUntilChanged()

    val topFrequentCategories = filter
        .map { if (it.isEmpty()) database.categoryDao.topFrequentCategories else emptyList() }
        .map { it.toImmutableList() }

    val categories = combine(database.categoryDao.getStructured(), filter) { categories, filter ->
        filterCategories(categories, filter)
    }.map { it.toImmutableList() }

    val accounts
        get() = combine(
            database.accountRepo.allWithCurrency.map { it.toMutableList() },
            preferenceAccessor.accountsOrderFlow,
            preferenceAccessor.showClosedAccountsFlow
        ) { accounts, order, showClosed ->
            if (order.isNotEmpty()) {
                for ((index, id) in order.withIndex()) {
                    accounts.find { it.account.id == id }?.let {
                        val newIndex = max(0, min(index, accounts.size - 1))
                        accounts.remove(it)
                        accounts.add(newIndex, it)
                    }
                }
            }
            accounts.filter { showClosed || it.account.isOpen }
        }
            .onEach {
                it
                    .filter { account -> account.hasNoCurrency() }
                    .forEach { account -> account.currency = Currency.UNKNOWN }
            }
            .combine(filter) {accounts, filter ->
                accounts.filter { it.account.name.contains(filter, true) }
            }
            .map { it.toImmutableList() }

    fun setFilter(value: String) = _filterFlow.update { value }

    fun setLastUsedCategoryId(value: UUID) {
        preferenceAccessor.resetLastUsedTransferAccount()
        preferenceAccessor.lastUsedCategoryId = value
    }

    fun setLastUsedTransferAccountId(value: UUID) {
        preferenceAccessor.resetLastUsedCategory()
        preferenceAccessor.lastUsedTransferAccountId = value
    }

    private fun filterCategories(
        categories: List<CategoryWithLevel>,
        query: String
    ): List<CategoryWithLevel> {
        if (query.isBlank())
            return categories

        val directMatches = categories.filter { it.name.contains(query, true) }
        val result = mutableListOf<CategoryWithLevel>()
        for (match in directMatches) {
            result.add(match)
            var parentId = match.parentId
            while (parentId != null) {
                val p = categories.find { it.id == parentId }
                p?.let { result.add(it) }
                parentId = p?.parentId
            }
        }
        return result.distinctBy { it.id }.sortedBy { "${if (it.isIncome) 0 else 1}${it.fullName}" }
    }

    val activateCategorySearch
        get() = transactionPreferenceAccessor.activateCategorySearch
}
