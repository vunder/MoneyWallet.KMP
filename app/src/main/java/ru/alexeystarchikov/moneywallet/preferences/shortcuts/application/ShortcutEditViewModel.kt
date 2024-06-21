package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ShortcutEditViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val provider: ShortcutsProvider,
    private val contactsReader: SystemContactsProvider
) : ViewModel() {
    //    private val categoryId = savedStateHandle.getStateFlow<UUID?>("categoryId", null)
    private val accountId = savedStateHandle.getStateFlow<UUID?>("accountId", null)
        .map { it ?: preferenceAccessor.lastUsedAccountId }
    private val categoryIdOrAccountId =
        savedStateHandle.getStateFlow("categoryOrAccount", "category")
    private val _tags = savedStateHandle.getStateFlow<List<String>>("tags", emptyList())

    val shortText get() = savedStateHandle.get<String>("shortText") ?: ""
    val longText get() = savedStateHandle.get<String>("longText") ?: ""

    //    val category = categoryId
//        .flatMapLatest { id ->
//            id?.let { database.categoryDao.getFlow(id) } ?: run { flowOf(null) }
//        }
    val categoryText = categoryIdOrAccountId
        .flatMapLatest { type ->
            Log.d("", "categoryIdOrAccountId $type")
            if (type == "category") {
                savedStateHandle.getStateFlow<UUID?>("categoryId", null)
                    .flatMapLatest { id ->
                        if (id != null)
                            database.categoryDao.getFlow(id).map { it?.fullName }
                        else
                            flowOf(null)
                    }
            } else {
                savedStateHandle.getStateFlow<UUID?>("transferAccountId", null)
                    .flatMapLatest { id ->
                        if (id != null)
                            database.accountDao.getLive(id).map { it?.name?.let { t -> "[$t]" } }
                        else
                            flowOf(null)
                    }
            }
        }
    val account = accountId
        .flatMapLatest { id ->
            database.accountDao.getWithCurrencyFlow(id)
                .map {
                    it?.let {
                        if (savedStateHandle.get<UUID>("accountId")?.isNotEmpty() != true)
                            savedStateHandle["accountId"] = it.account.id
                        it
                    } ?: database.accountDao.firstWithCurrency()?.let { item ->
                        savedStateHandle["accountId"] = item.account.id
                        item
                    }
                }
        }
        .map {
            it ?: AccountWithCurrency().apply {
                account = Account()
                currency = Currency.UNKNOWN
            }
        }
    val amountText = combine(
        account,
        savedStateHandle.getStateFlow("amount", BigDecimal.ZERO)
    ) { account, amount ->
        account.currency.amountToText(amount)
    }
    val receiverText = savedStateHandle.getStateFlow<UUID?>("receiverId", null)
        .map { if (it != null) database.receiverDao[it] else null }
        .map { it?.name }
    val projectText = savedStateHandle.getStateFlow<UUID?>("projectId", null)
        .map { if (it != null) database.projectDao[it] else null }
        .map { it?.fullName }
    val isConfirmed get() = savedStateHandle.get<Boolean>("confirmation") ?: false
    val memoText get() = savedStateHandle.get<String>("memo") ?: ""
    val contactText get() = savedStateHandle.get<String>("contact") ?: ""
    private val _canReadContacts = savedStateHandle.getStateFlow("can-read-contacts", false)
    private val _systemContacts = _canReadContacts
        .filter { it }
        .map { contactsReader.getContacts() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())
    val contacts = combine(_systemContacts, savedStateHandle.getStateFlow("contact", "")) {contacts, contact ->
        contacts.filter { it.contains(contact, ignoreCase = true) }.toImmutableList()
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    val tags = _tags
        .map { it.toImmutableList() }
        .stateIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, persistentListOf())
    val allTags = database.tagDao.allNamesFlow()
        .map { it.toImmutableList() }
        .stateIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, persistentListOf())

    fun setShortcutId(value: String?) {
        val info = value?.let { provider.getById(it) } ?: return

        savedStateHandle["id"] = value
        savedStateHandle["shortText"] = info.shortText
        savedStateHandle["longText"] = info.longText
        setAmount(info.transaction.amount)
        info.transaction.categoryId?.let { setCategoryId(it) }
        setAccountId(info.transaction.accountId)
        info.transaction.receiverId?.let { setReceiverId(it) }
        info.transaction.projectId?.let { setProjectId(it) }
        savedStateHandle["confirmation"] = info.transaction.isConfirmed
        savedStateHandle["memo"] = info.transaction.memo
        savedStateHandle["contact"] = info.transaction.contact
        info.tags?.let { savedStateHandle["tags"] = it }
    }

    val amount: BigDecimal
        get() = savedStateHandle.get<BigDecimal>("amount") ?: BigDecimal.ZERO

    fun setAmount(value: BigDecimal) = savedStateHandle.set("amount", value)

    fun setCategoryId(value: UUID?) {
        savedStateHandle.remove<UUID?>("transferAccountId")
        savedStateHandle["categoryId"] = value
        savedStateHandle["categoryOrAccount"] = "category"
    }

    fun setTransferAccountId(value: UUID?) {
        savedStateHandle.remove<UUID?>("categoryId")
        savedStateHandle["transferAccountId"] = value
        savedStateHandle["categoryOrAccount"] = "account"
    }

    fun setReceiverId(value: UUID?) = savedStateHandle.set("receiverId", value)

    fun setAccountId(value: UUID) = savedStateHandle.set("accountId", value)

    fun setProjectId(value: UUID?) = savedStateHandle.set("projectId", value)

    fun saveShortcut(
        shortText: String,
        longText: String,
        memoText: String,
        contactText: String
    ) {
        val transaction = Transaction().apply {
            accountId = savedStateHandle["accountId"] ?: emptyGuid()
            amount = savedStateHandle["amount"] ?: BigDecimal.ZERO
            categoryId = savedStateHandle["categoryId"]
            projectId = savedStateHandle["projectId"]
            receiverId = savedStateHandle["receiverId"]
            memo = memoText.trim().ifBlank { null }
            isConfirmed = this@ShortcutEditViewModel.isConfirmed
            contact = contactText.trim().ifBlank { null }
        }

        var id = savedStateHandle.get<String>("id")
        if (id.isNullOrBlank()) {
            id = provider.add(shortText, longText, transaction, _tags.value)
            provider.pin(id)
        } else {
            provider.update(id, shortText, longText, transaction, _tags.value)
        }
    }

    fun getReceiverId(): UUID? = savedStateHandle["receiverId"]
    fun getCategoryId(): UUID? = savedStateHandle["categoryId"]
    fun getProjectId(): UUID? = savedStateHandle["projectId"]
    fun getAccountId(): UUID? = savedStateHandle["accountId"]

    fun addTag(value: String) {
        savedStateHandle["tags"] =  _tags.value + listOf(value)
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] = _tags.value - setOf(value)
    }

    fun setCanReadContacts(value: Boolean) = savedStateHandle.set("can-read-contacts", value)

    val useContacts = transactionPreferenceAccessor.useContacts
}
