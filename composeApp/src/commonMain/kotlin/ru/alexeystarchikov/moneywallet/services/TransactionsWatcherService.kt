package ru.alexeystarchikov.moneywallet.services

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationModel
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.math.absoluteValue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class TransactionsWatcherService(
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val platform: Platform,
    private val widgetHelper: WidgetHelper,
    private val syncStatusProvider: SynchronizationStatusProvider,
) {
    private val _job = Job()
    private var _eventsReceiver = EventsReceiver()
    private var _yearMonth = 0
    private val syncFlow = MutableStateFlow<Long>(0)
    private val transactionChangeFlow = MutableStateFlow<Long>(0)
    private val changedAccounts = mutableSetOf<Uuid>()
    private var autoSyncWifiOnly = false

    fun destroy() {
        _job.cancel()
        _eventsReceiver.unsubscribe()
    }

    private suspend fun onTransactionNotification(pair: TransactionNotificationPair) {
        Log.d(
            "TransactionsWatcherService",
            "onTransactionNotification first=${pair.first?.Transaction?.Amount} second=${pair.second?.Transaction?.Amount}"
        )
        try {
            if (pair.first != null) {
                processTransactionForReview(pair.first, true)
                processTransactionForBudgets(pair.first, true)
            }
            if (pair.second != null) {
                processTransactionForReview(pair.second, false)
                processTransactionForBudgets(pair.second, false)
            }
        } catch (ex: Throwable) {
            CrashesHelper.logError(
                ex,
                "onTransactionNotification",
                mutableMapOf("pair" to Json.encodeToString(pair))
            )
        }
    }

    private suspend fun processTransactionForReview(
        transactionNotification: TransactionNotification,
        negative: Boolean
    ) {
        doProcessTransactionForReview(
            transactionNotification.Transaction,
            transactionNotification.OtherTransaction != null,
            negative
        )
        if (transactionNotification.OtherTransaction != null) {
            doProcessTransactionForReview(
                transactionNotification.OtherTransaction,
                true,
                negative
            )
        }
    }

    private suspend fun doProcessTransactionForReview(
        transaction: TransactionNotificationModel?,
        isTransfer: Boolean,
        negative: Boolean
    ) {
        if (transaction?.Amount == null
            || transaction.Account == null
            || transaction.Amount!!.compareTo(BigDecimal.ZERO) == 0
            || !database.accountDao.isConsidered(transaction.Account!!.id)
        ) {
            return
        }
        var amount = transaction.Amount ?: BigDecimal.zero()
        val currency =
            database.currencyDao.getForAccount(transaction.Account!!.id) ?: Currency.UNKNOWN
        if (!currency.isMain) {
            val rate = database.currencyRateDao.getActualRate(
                currency.id,
                transaction.Date,
                platform.timeZoneSeconds
            )
            if (rate.rate!!.absoluteValue > 1e-6) {
                amount = amount.multiply(BigDecimal.fromDouble(rate.rate!!))
            }
        }
        dashboardStorage.updateIfNeeded { accessor ->
            val positiveAmount = amount > BigDecimal.ZERO
            val reviewHelper = DashboardHelper(_yearMonth)
            if (!isTransfer) {
                val lastUpdateDate =
                    Instant.fromEpochMilliseconds(accessor.lastUpdateDate).toLocalDateTime(
                        TimeZone.currentSystemDefault()
                    )
                // Day
                if (transaction.Date!! > reviewHelper.dayStart
                    && transaction.Date!! < reviewHelper.dayEnd
                ) {
                    val outsideDailyRange =
                        lastUpdateDate > reviewHelper.dayEnd || lastUpdateDate < reviewHelper.dayStart
                    if (positiveAmount) {
                        accessor.updateDailyIncome {
                            val dailyAmount = if (outsideDailyRange) BigDecimal.zero() else it
                            if (negative) dailyAmount.subtract(amount) else dailyAmount.add(amount)
                        }
                    } else {
                        accessor.updateDailyExpense {
                            val dailyAmount = if (outsideDailyRange) BigDecimal.zero() else it
                            if (negative) dailyAmount.subtract(amount) else dailyAmount.add(amount)
                        }
                    }
                }
                // Week
                if (transaction.Date!! > reviewHelper.weekStart
                    && transaction.Date!! < reviewHelper.weekEnd
                ) {
                    val outsideWeeklyRange =
                        lastUpdateDate > reviewHelper.weekEnd || lastUpdateDate < reviewHelper.weekStart
                    if (positiveAmount) {
                        accessor.updateWeeklyIncome {
                            val weeklyAmount = if (outsideWeeklyRange) BigDecimal.zero() else it
                            if (negative) weeklyAmount.subtract(amount) else weeklyAmount.add(amount)
                        }
                    } else {
                        accessor.updateWeeklyExpense {
                            val weeklyAmount = if (outsideWeeklyRange) BigDecimal.zero() else it
                            if (negative) weeklyAmount.subtract(amount) else weeklyAmount.add(amount)
                        }
                    }
                }
                // Month
                if (transaction.Date!! > reviewHelper.monthStart
                    && transaction.Date!! < reviewHelper.monthEnd
                ) {
                    val outsideMonthlyRange =
                        lastUpdateDate > reviewHelper.monthEnd || lastUpdateDate < reviewHelper.monthStart
                    if (positiveAmount) {
                        accessor.updateMonthlyIncome {
                            val monthlyAmount = if (outsideMonthlyRange) BigDecimal.zero() else it
                            if (negative) monthlyAmount.subtract(amount) else monthlyAmount.add(
                                amount
                            )
                        }
                    } else {
                        accessor.updateMonthlyExpense {
                            val monthlyAmount = if (outsideMonthlyRange) BigDecimal.zero() else it
                            if (negative) monthlyAmount.subtract(amount) else monthlyAmount.add(
                                amount
                            )
                        }
                    }
                }
                // Year
                if (transaction.Date!! > reviewHelper.yearStart
                    && transaction.Date!! < reviewHelper.yearEnd
                ) {
                    val outsideYearlyRange =
                        lastUpdateDate > reviewHelper.yearEnd || lastUpdateDate < reviewHelper.yearStart
                    if (positiveAmount) {
                        accessor.updateYearlyIncome {
                            val yearlyAmount = if (outsideYearlyRange) BigDecimal.zero() else it
                            if (negative) yearlyAmount.subtract(amount) else yearlyAmount.add(amount)
                        }
                    } else {
                        accessor.updateYearlyExpense {
                            val yearlyAmount = if (outsideYearlyRange) BigDecimal.zero() else it
                            if (negative) yearlyAmount.subtract(amount) else yearlyAmount.add(amount)
                        }
                    }
                }
            }
            //Total balance
            accessor.updateTotal {
                if (negative) it.subtract(amount) else it.add(amount)
            }
        }
    }

    private suspend fun processTransactionForBudgets(
        notification: TransactionNotification,
        negative: Boolean
    ) {
        if (notification.Transaction?.Amount == null
            || notification.Transaction!!.Amount!!.compareTo(BigDecimal.ZERO) == 0
            || notification.Transaction?.Account == null
            || !notification.Transaction!!.Account!!.isConsiderBalance
        ) {
            return
        }
        Log.d(
            "TransactionsWatcherService",
            "processTransactionForBudgets notification=${notification.Transaction?.Amount} negative=$negative"
        )
        val budgets = database.budgetDao.allObservable.first()
        for (budget in budgets) {
            val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
            Log.d(
                "TransactionsWatcherService",
                "budget ${budget.name} date=${notification.Transaction!!.Date} dateStart=${budgetTypeHelper.dateStart} dateEnd=${budgetTypeHelper.dateEnd}"
            )
            if (notification.Transaction!!.Date!! >= budgetTypeHelper.dateStart &&
                notification.Transaction!!.Date!! < budgetTypeHelper.dateEnd
            ) {
                val categories = database.budgetDao.getCategories(budget.id)
                val accounts = database.budgetDao.getAccounts(budget.id)
                val projects: MutableList<Project?> =
                    database.budgetDao.getProjects(budget.id).toMutableList()
                if (database.budgetDao.hasNullProject(budget.id) && projects.isNotEmpty()) {
                    projects.add(null)
                }
                val receivers: MutableList<Receiver?> =
                    database.budgetDao.getReceivers(budget.id).toMutableList()
                if (database.budgetDao.hasNullReceiver(budget.id) && receivers.isNotEmpty()) {
                    receivers.add(null)
                }
                val tags = database.budgetDao.getTags(budget.id)
                doProcessTransactionForBudgets(
                    budget, notification.Transaction, categories, accounts,
                    projects, receivers, tags, negative
                )
                if (notification.OtherTransaction != null) {
                    doProcessTransactionForBudgets(
                        budget, notification.OtherTransaction, categories, accounts,
                        projects, receivers, tags, negative
                    )
                }
            }
        }
    }

    private suspend fun doProcessTransactionForBudgets(
        budget: Budget,
        transaction: TransactionNotificationModel?,
        categories: List<Category>,
        accounts: List<Account>,
        projects: List<Project?>,
        receivers: List<Receiver?>,
        tags: List<String>,
        negative: Boolean
    ) {
        val hasSplits = transaction!!.Splits != null && transaction.Splits!!.isNotEmpty()
        if (accounts.isNotEmpty() && !accounts.contains(transaction.Account)) {
            Log.d(
                "TransactionsWatcherService",
                "doProcessTransactionForBudgets ${budget.name} missed accounts"
            )
            return
        }
        if ((transaction.Category == null || !categories.contains(transaction.Category!!)) && !hasSplits) {
            Log.d(
                "TransactionsWatcherService",
                "doProcessTransactionForBudgets ${budget.name} missed categories"
            )
            return
        }
        if (projects.isNotEmpty() && !projects.contains(transaction.Project) && !hasSplits) {
            Log.d(
                "TransactionsWatcherService",
                "doProcessTransactionForBudgets ${budget.name} missed projects"
            )
            return
        }
        if (receivers.isNotEmpty() && !receivers.contains(transaction.Receiver)) {
            Log.d(
                "TransactionsWatcherService",
                "doProcessTransactionForBudgets ${budget.name} missed receivers"
            )
            Log.d(
                "TransactionsWatcherService",
                "   transaction.Receiver=${transaction.Receiver?.name} receivers=${
                    receivers.joinToString(
                        ","
                    ) { it?.name ?: "<null>" }
                }")
            return
        }
        if (tags.isNotEmpty()
            && transaction.Tags != null
            && tags.intersect(transaction.Tags!!.toSet()).isNotEmpty()
        ) {
            Log.d(
                "TransactionsWatcherService",
                "doProcessTransactionForBudgets ${budget.name} missed tags"
            )
            return
        }
        var balance = budget.balance
        val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
        if (balance == null || budget.lastUpdate == null || budgetTypeHelper.dateStart > budget.lastUpdate!! || budgetTypeHelper.dateEnd <= budget.lastUpdate!!) {
            balance = BudgetBalanceHelper.getBudgetBalance(budget, database, currentLocalDateTime())
        }
        Log.d(
            "TransactionsWatcherService",
            "doProcessTransactionForBudgets ${budget.name} budget.balance=${budget.balance?.toPlainString()} balance=${balance.toPlainString()} hasSplits=$hasSplits"
        )
        val currency = database.currencyDao.get(transaction.Account!!.currencyId)!!
        val rate = BigDecimal.fromDouble(database.currencyRateDao.getActualRate(currency.id).rate!!)
        if (!hasSplits) {
            balance =
                if (negative)
                    balance.subtract(transaction.Amount!!.multiply(rate))
                else
                    balance.add(transaction.Amount!!.multiply(rate))
            Log.d(
                "TransactionsWatcherService",
                "doProcessTransactionForBudgets ${budget.name} updated balance=${balance.toPlainString()}"
            )
        } else {
            for (split in transaction.Splits!!) {
                if (split.category == null || !categories.contains(split.category)) {
                    continue
                }
                if (projects.isNotEmpty() && !projects.contains(split.project)) {
                    continue
                }
                balance =
                    if (negative)
                        balance!!.subtract(split.amount.multiply(rate))
                    else
                        balance!!.add(split.amount.multiply(rate))
                Log.d(
                    "TransactionsWatcherService",
                    "doProcessTransactionForBudgets ${budget.name} split $split updated balance=${balance.toPlainString()}"
                )
            }
        }
        if (budget.balance == null || budget.balance!!.compareTo(balance!!) != 0) {
            budget.balance = balance
            budget.lastUpdate = currentLocalDateTime()
            Log.d(
                "TransactionsWatcherService",
                "update budget \"${budget.name}\" with balance=${budget.balance?.toPlainString()}"
            )
            database.budgetDao.update(budget)
        }
    }

    private fun onAccountUpdated() {
        Log.d("app", "onAccountUpdated $changedAccounts")
        val tempSet = changedAccounts.toSet()
        changedAccounts.clear()
        CoroutineScope(Dispatchers.IO).launch {
            val accounts = database.accountRepo.allWithBalance.first()
                .filter { tempSet.contains(it.id) }
            for (account in accounts) {
                database.accountDao.updateAccountBalance(account.id)
            }
            val currencies = combine(
                database.currencyRepo.observeAll,
                transactionPreferenceAccessor.preserveDecimalsFlow
            ) { list, preserveDecimals ->
                list
                    .onEach { it.setPreserveDecimals(preserveDecimals) }
                    .associateBy { it.id }
            }.first()
            widgetHelper.updateAccountWidgets(accounts, currencies)
        }
        //AccountBalance widgets
        CoroutineScope(Dispatchers.Default).launch {
            widgetHelper.updateAccountsListWidget()
        }
    }

    private fun onChanges() {
        syncStatusProvider.singleAutoLaunch(autoSyncWifiOnly)
    }

    init {
        CoroutineScope(_job + Dispatchers.IO).launch {
            preferenceAccessor.yearlyDashboardValuesMonthFlow
                .collect { _yearMonth = it }
        }
        CoroutineScope(_job + Dispatchers.IO).launch {
            combine(
                syncPreferenceAccessor.autoSyncEnabledFlow,
                syncPreferenceAccessor.syncEnabledFlow
            ) { p1, p2 -> p1 && p2 }
                .filter { it }
                .flatMapLatest { syncFlow.filter { it > 0 }.debounce(10.seconds) }
                .collect { onChanges() }
        }
        CoroutineScope(_job + Dispatchers.IO).launch {
            transactionChangeFlow
                .filter { it > 0 }
                .debounce(1.seconds)
                .collect { onAccountUpdated() }
        }
        CoroutineScope(Dispatchers.IO).launch {
            syncPreferenceAccessor.autoSyncWifiOnlyFlow.collect { autoSyncWifiOnly = it }
        }

        _eventsReceiver
            .subscribe<TransactionNotificationPair> {
                onTransactionNotification(it)

                syncFlow.update { x -> x + 1 }
                val oldSize = changedAccounts.size
                if (it.first?.Transaction?.Amount != it.second?.Transaction?.Amount) {
                    it.first?.Transaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                    it.second?.Transaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                }
                if (it.first?.OtherTransaction?.Amount != it.second?.OtherTransaction?.Amount) {
                    it.first?.OtherTransaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                    it.second?.OtherTransaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                }
                if (it.first?.Transaction?.Account?.id != it.second?.Transaction?.Account?.id) {
                    it.first?.Transaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                    it.second?.Transaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                }
                if (it.first?.OtherTransaction?.Account?.id != it.second?.OtherTransaction?.Account?.id) {
                    it.first?.OtherTransaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                    it.second?.OtherTransaction?.Account?.id?.let { x -> changedAccounts.add(x) }
                }
                if (oldSize != changedAccounts.size) {
                    Log.d("app", "pushing transactionChangeFlow")
                    transactionChangeFlow.update { x -> x + 1 }
                }
            }
        _eventsReceiver
            .subscribe<DataChangeNotification> {
                database.notifyTableChange(it.dataTable)
                syncFlow.update { x -> x + 1 }
                if (it.dataTable == "Account") {
                    val account = it.model as Account
                    if (account.id.isEmpty() && account.currencyId.isEmpty()) {
                        widgetHelper.updateAllAccountWidgets()
                    } else {
                        database.currencyRepo.observeAll
                            .map { x -> x.firstOrNull { c -> c.id == account.currencyId } }
                            .flatMapLatest { transactionPreferenceAccessor.preserveDecimalsFlow.map { x -> it to x } }
                            .map { x ->
                                x.first?.setPreserveDecimals(x.second)
                                x.first
                            }
                            .take(1)
                            .filterNotNull()
                            .collect { currency ->
                                widgetHelper.updateAccountWidget(
                                    account,
                                    currency
                                )
                            }
                    }
                } else if (it.dataTable == "Transaction") {
                    widgetHelper.updateTransactionsWidget()
                }
            }
        _eventsReceiver
            .subscribe<SqlTableNotification> {
                database.notifyTableChange(it.tableName)
            }
    }
}
