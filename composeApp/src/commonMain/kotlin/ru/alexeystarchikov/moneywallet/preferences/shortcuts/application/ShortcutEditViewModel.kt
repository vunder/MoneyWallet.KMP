package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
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
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.displayName
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ShortcutEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val provider: ShortcutsProvider,
    private val contactsReader: SystemContactsProvider,
    private val platform: Platform,
) : ViewModel() {
    //    private val categoryId = savedStateHandle.getStateFlow<String?>("categoryId", null)
//    .map { it?.toUUID() }
    private val accountId = savedStateHandle.getStateFlow<String?>("accountId", null)
        .map { it?.toUUID() }
        .flatMapLatest {
            if (it != null)
                flowOf(it)
            else
                preferenceAccessor.lastUsedAccountIdFlow
        }
    private val categoryIdOrAccountId =
        savedStateHandle.getStateFlow("categoryOrAccount", "category")
    private val _tags = savedStateHandle.getStateFlow<List<String>>("tags", emptyList())

    val shortText = savedStateHandle.getStateFlow("shortText", "")
    val longText = savedStateHandle.getStateFlow("longText", "")

    //    val category = categoryId
//        .flatMapLatest { id ->
//            id?.let { database.categoryDao.getFlow(id) } ?: run { flowOf(null) }
//        }
    val categoryText = categoryIdOrAccountId
        .flatMapLatest { type ->
            Log.d("", "categoryIdOrAccountId $type")
            if (type == "category") {
                savedStateHandle.getStateFlow<String?>("categoryId", null)
                    .map { it?.toUUID() }
                    .flatMapLatest { id ->
                        if (id != null)
                            database.categoryDao.getFlow(id).map { it?.fullName }
                        else
                            flowOf(null)
                    }
            } else {
                savedStateHandle.getStateFlow<String?>("transferAccountId", null)
                    .map { it?.toUUID() }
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
            if (id != null) {
                database.accountDao.getLive(id).onEach {
                    if (savedStateHandle.get<String?>("accountId")?.toUUID()
                            ?.isNotEmpty() != true && it != null
                    )
                        savedStateHandle["accountId"] = it.id.asString()
                }
            } else {
                database.accountDao.all
                    .map { it.firstOrNull() }
                    .onEach {
                        if (it != null)
                            savedStateHandle["accountId"] = it.id.asString()
                    }
                    .map { it ?: Account.UNKNOWN }
            }
        }
        .filterNotNull()
        .distinctUntilChangedBy { it.id }
        .flatMapLatest { account ->
            database.currencyDao.byId(account.currencyId).filterNotNull().map { account to it }
        }
    val accountName = account.map { it.first.name }
    val accountBalance = combine(account, transactionPreferenceAccessor.preserveDecimalsFlow)
    { (account, currency), preserveDecimals ->
        account.balance.formatWith(
            platform,
            currency,
            preserveDecimals
        )
    }
    val amountText = combine(
        account.map { it.second },
        transactionPreferenceAccessor.preserveDecimalsFlow,
        savedStateHandle.getStateFlow("amount", BigDecimal.zero().convertToString())
            .map { it.convertToBigDecimal() }
    ) { currency, preserveDecimals, amount ->
        amount.formatWith(platform, currency, preserveDecimals)
    }
    val receiverText = savedStateHandle.getStateFlow<String?>("receiverId", null)
        .map { it?.toUUID() }
        .map { if (it != null) database.receiverDao.get(it) else null }
        .map { it?.displayName }
    val projectText = savedStateHandle.getStateFlow<String?>("projectId", null)
        .map { it?.toUUID() }
        .map { if (it != null) database.projectDao.get(it) else null }
        .map { it?.fullName }
    val confirmed = savedStateHandle.getStateFlow("confirmation", false)
    val memoText = savedStateHandle.getStateFlow("memo", "")
    val contactText = savedStateHandle.getStateFlow("contact", "")
    val fieldsOrder = transactionPreferenceAccessor.fieldsOrderFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())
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

    /**
     * Loads the shortcut once: the screen calls this on every recomposition,
     * and loading again would overwrite the user's edits
     */
    fun setShortcutId(value: String?) {
        if (savedStateHandle.get<String>("id") == value) return
        val info = value?.let { provider.getById(it) } ?: return

        savedStateHandle["id"] = value
        setShortText(info.shortText)
        setLongText(info.longText ?: "")
        setAmount(info.transaction.amount)
        info.transaction.categoryId?.let { setCategoryId(it) }
        setAccountId(info.transaction.accountId)
        info.transaction.receiverId?.let { setReceiverId(it) }
        info.transaction.projectId?.let { setProjectId(it) }
        setConfirmed(info.transaction.isConfirmed)
        setMemo(info.transaction.memo ?: "")
        setContact(info.transaction.contact ?: "")
        info.tags?.let { savedStateHandle["tags"] = it }
    }

    fun setShortText(value: String) = savedStateHandle.set("shortText", value)

    fun setLongText(value: String) = savedStateHandle.set("longText", value)

    fun setConfirmed(value: Boolean) = savedStateHandle.set("confirmation", value)

    fun setMemo(value: String) = savedStateHandle.set("memo", value)

    fun setContact(value: String) = savedStateHandle.set("contact", value)

    val amount: BigDecimal
        get() = savedStateHandle.get<String>("amount")?.convertToBigDecimal() ?: BigDecimal.zero()

    fun setAmount(value: BigDecimal) = savedStateHandle.set("amount", value.convertToString())

    fun setCategoryId(value: Uuid?) {
        savedStateHandle.remove<String?>("transferAccountId")
        savedStateHandle["categoryId"] = value?.asString()
        savedStateHandle["categoryOrAccount"] = "category"
    }

    fun setTransferAccountId(value: Uuid?) {
        savedStateHandle.remove<String?>("categoryId")
        savedStateHandle["transferAccountId"] = value?.asString()
        savedStateHandle["categoryOrAccount"] = "account"
    }

    fun setReceiverId(value: Uuid?) = savedStateHandle.set("receiverId", value?.asString())

    fun setAccountId(value: Uuid) = savedStateHandle.set("accountId", value.asString())

    fun setProjectId(value: Uuid?) = savedStateHandle.set("projectId", value?.asString())

    /**
     * @return false when the shortcut has no short title and can't be saved
     */
    fun saveShortcut(): Boolean {
        val shortText = shortText.value
        val longText = longText.value.ifBlank { null }
        if (shortText.isEmpty()) return false

        val transaction = Transaction().apply {
            accountId = savedStateHandle.get<String>("accountId")?.toUUID() ?: emptyGuid()
            amount =
                savedStateHandle.get<String>("amount")?.convertToBigDecimal() ?: BigDecimal.zero()
            categoryId = savedStateHandle.get<String>("categoryId")?.toUUID()
            projectId = savedStateHandle.get<String>("projectId")?.toUUID()
            receiverId = savedStateHandle.get<String>("receiverId")?.toUUID()
            memo = memoText.value.trim().ifBlank { null }
            isConfirmed = confirmed.value
            contact = contactText.value.trim().ifBlank { null }
        }

        var id = savedStateHandle.get<String>("id")
        if (id.isNullOrBlank()) {
            id = provider.add(shortText, longText, transaction, _tags.value)
            provider.pin(id)
        } else {
            provider.update(id, shortText, longText, transaction, _tags.value)
        }
        return true
    }

    fun getReceiverId(): Uuid? = savedStateHandle.get<String>("receiverId")?.toUUID()
    fun getCategoryId(): Uuid? = savedStateHandle.get<String>("categoryId")?.toUUID()
    fun getProjectId(): Uuid? = savedStateHandle.get<String>("projectId")?.toUUID()
    fun getAccountId(): Uuid? = savedStateHandle.get<String>("accountId")?.toUUID()

    fun addTag(value: String) {
        savedStateHandle["tags"] = _tags.value + listOf(value)
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] = _tags.value - setOf(value)
    }

    fun setCanReadContacts(value: Boolean) = savedStateHandle.set("can-read-contacts", value)

    val useContacts = transactionPreferenceAccessor.useContactsFlow
}
