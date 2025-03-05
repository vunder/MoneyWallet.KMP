package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class ShortcutEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val provider: ShortcutsProvider,
    private val contactsReader: SystemContactsProvider
) : ViewModel() {
    //    private val categoryId = savedStateHandle.getStateFlow<Uuid?>("categoryId", null)
    private val accountId = savedStateHandle.getStateFlow<Uuid?>("accountId", null)
        .flatMapLatest {
            if (it != null)
                flowOf(it)
            else
                preferenceAccessor.lastUsedAccountIdFlow
        }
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
                savedStateHandle.getStateFlow<Uuid?>("categoryId", null)
                    .flatMapLatest { id ->
                        if (id != null)
                            database.categoryDao.getFlow(id).map { it?.fullName }
                        else
                            flowOf(null)
                    }
            } else {
                savedStateHandle.getStateFlow<Uuid?>("transferAccountId", null)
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
            if (id != null)
                database.accountDao.getLive(id).onEach {
                    if (savedStateHandle.get<Uuid>("accountId")?.isNotEmpty() != true && it != null)
                        savedStateHandle["accountId"] = it.id
                }
            else
                flowOf(database.accountDao.first()?.let {
                    savedStateHandle["accountId"] = it.id
                    it
                })
        }
        .filterNotNull()
        .distinctUntilChangedBy { it.id }
        .flatMapLatest { account ->
            database.currencyRepo.byId(account.currencyId).filterNotNull().map { account to it }
        }
    val amountText = combine(
        account,
        savedStateHandle.getStateFlow("amount", BigDecimal.ZERO)
    ) { account, amount ->
        account.second.amountToText(amount)
    }
    val receiverText = savedStateHandle.getStateFlow<Uuid?>("receiverId", null)
        .map { if (it != null) database.receiverDao[it] else null }
        .map { it?.name }
    val projectText = savedStateHandle.getStateFlow<Uuid?>("projectId", null)
        .map { if (it != null) database.projectDao[it] else null }
        .map { it?.fullName }
    val isConfirmed get() = savedStateHandle.get<Boolean>("confirmation") ?: false
    val memoText get() = savedStateHandle.get<String>("memo") ?: ""
    val contactText get() = savedStateHandle.get<String>("contact") ?: ""
    private val _canReadContacts = savedStateHandle.getStateFlow("can-read-contacts", false)
    val systemContacts = _canReadContacts
        .filter { it }
        .map { contactsReader.getContacts().toImmutableList() }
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

    fun setCategoryId(value: Uuid?) {
        savedStateHandle.remove<Uuid?>("transferAccountId")
        savedStateHandle["categoryId"] = value
        savedStateHandle["categoryOrAccount"] = "category"
    }

    fun setTransferAccountId(value: Uuid?) {
        savedStateHandle.remove<Uuid?>("categoryId")
        savedStateHandle["transferAccountId"] = value
        savedStateHandle["categoryOrAccount"] = "account"
    }

    fun setReceiverId(value: Uuid?) = savedStateHandle.set("receiverId", value)

    fun setAccountId(value: Uuid) = savedStateHandle.set("accountId", value)

    fun setProjectId(value: Uuid?) = savedStateHandle.set("projectId", value)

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

    fun getReceiverId(): Uuid? = savedStateHandle["receiverId"]
    fun getCategoryId(): Uuid? = savedStateHandle["categoryId"]
    fun getProjectId(): Uuid? = savedStateHandle["projectId"]
    fun getAccountId(): Uuid? = savedStateHandle["accountId"]

    fun addTag(value: String) {
        savedStateHandle["tags"] = _tags.value + listOf(value)
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] = _tags.value - setOf(value)
    }

    fun setCanReadContacts(value: Boolean) = savedStateHandle.set("can-read-contacts", value)

    val useContacts = transactionPreferenceAccessor.useContactsFlow
}
