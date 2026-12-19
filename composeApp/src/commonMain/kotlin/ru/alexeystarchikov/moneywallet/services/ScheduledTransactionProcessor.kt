package ru.alexeystarchikov.moneywallet.services

import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import ru.alexeystarchikov.moneywallet.helpers.skip
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import me.kosert.flowbus.GlobalBus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_schedule_execution_message
import moneywallet.composeapp.generated.resources.notifications_schedule_execution_title
import moneywallet.composeapp.generated.resources.notifications_schedule_interest_memo
import moneywallet.composeapp.generated.resources.notifications_schedule_interest_message
import moneywallet.composeapp.generated.resources.notifications_schedule_interest_tax_memo
import moneywallet.composeapp.generated.resources.notifications_schedule_interest_title
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_day_after_tomorrow
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_day_before_yesterday
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_days_ago
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_days_later
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_execute_count
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_expired_count
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_title
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_today
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_today_count
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_tomorrow
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_yesterday
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.ScheduledTransactionsNotifier
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.execute
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

class ScheduledTransactionProcessor(
    private val database: IMoneyWalletDatabase,
    private val memoProcessor: MemoProcessor,
    private val calculateInterestUseCase: CalculateInterestUseCase,
    private val widgetHelper: WidgetHelper,
    private val notifier: ScheduledTransactionsNotifier,
    private val permissionsController: PermissionsController,
    private val platform: Platform,
    private val transactionPreferences: TransactionPreferenceAccessor
) {
    private val minDateTime = LocalDateTime(1900, 1, 1, 0, 0)

    suspend fun process(
        lastRun: LocalDateTime?,
        requestDatabaseSync: suspend () -> Unit = {}
    ): Boolean {
        notifier.init()
        var requestedPreprocessing = false
        val executed = processAutoExecution {
            requestedPreprocessing = true
            requestDatabaseSync()
        }
        val addedInterest = processAccountInterestExecution {
            if (!requestedPreprocessing)
                requestDatabaseSync()
        }
        return processScheduleNotifications(lastRun ?: minDateTime)
    }

    private suspend fun processAutoExecution(requestDatabaseSync: suspend () -> Unit = {}): Boolean {
        // Shifting to one day ahead to get rid of time o day comparison
        val tomorrow = currentLocalDateTime().date
            .plus(1, DateTimeUnit.DAY)
            .atTime(0, 0)
        var schedules = database.scheduledTransactionDao.getSchedule()
            .filter { it.nextPayDate <= tomorrow && it.isExecuteAutomatically }
        if (schedules.any()) {
            requestDatabaseSync()
        }
        schedules = database.scheduledTransactionDao.getSchedule()
            .filter { it.nextPayDate <= tomorrow && it.isExecuteAutomatically }
        var hadChanges = false
        for (scheduledTransaction in schedules) {
            val id = scheduledTransaction.execute(database, memoProcessor, automatically = true)
            hadChanges = true
            val transactionNotification =
                ModelFactory.toNotification(database, database.transactionDao.get(id))!!
            GlobalBus.post(TransactionNotificationPair(null, transactionNotification))
            notifyAutoExecutedTransaction(id, database)
        }
        return hadChanges
    }

    private suspend fun notifyAutoExecutedTransaction(id: Uuid, database: IMoneyWalletDatabase) {
        val transaction = database.transactionDao.get(id)
        val currency =
            database.currencyDao.getForAccount(transaction!!.accountId) ?: Currency.UNKNOWN
        val preserveDecimals = transactionPreferences.preserveDecimalsFlow.first()
        notifier.notify(
            TransactionEditRoutes.Editor.editDeepLink(id),
            getString(Res.string.notifications_schedule_execution_title),
            getString(
                Res.string.notifications_schedule_execution_message,
                transaction.amount.formatWith(platform, currency, preserveDecimals)
            )
        )
    }

    private suspend fun processAccountInterestExecution(requestDatabaseSync: suspend () -> Unit = {}): Boolean {
        var schedules = database.scheduledTransactionDao.getAccountInterestSchedule()
        if (schedules.any()) {
            requestDatabaseSync()
        }
        schedules = database.scheduledTransactionDao.getAccountInterestSchedule()
        var hadChanges = false
        for (scheduledTransaction in schedules) {
            val account =
                database.accountDao.get(scheduledTransaction.accountId) ?: Account.UNKNOWN
            // Interest payment
            val prevDate = scheduledTransaction.nextPayDate.date.minus(1, DateTimeUnit.MONTH)
            val tiers = InterestTiers.fromAdditionalInfo(account.additionalInfo)
            val result = calculateInterestUseCase(
                scheduledTransaction.accountId,
                tiers,
                prevDate,
                scheduledTransaction.nextPayDate.date.plus(1, DateTimeUnit.DAY)
            )
            val currency = database.currencyDao.getForAccount(scheduledTransaction.accountId)
                ?: Currency.UNKNOWN
            val interest = result.interest.roundBy(currency.digits)
            if (interest <= BigDecimal.ZERO) {
                // Nothing earned -> move the schedule on without a transaction
                scheduledTransaction.skip(database, null)
                scheduledTransaction.updateHistory(
                    database, null, emptyList(), emptyList(), ScheduleEditHistory.Skip, increaseTime = false
                )
                hadChanges = true
                continue
            }
            // Negative average balance has no meaningful effective rate -> show configured tier rates
            val rateText = result.effectiveRate?.format(2)
                ?: tiers.tiers.joinToString(" / ") { it.rate.format(2) }
            val scheduleToExecute = scheduledTransaction.copy(
                amount = interest,
                memo = getString(
                    Res.string.notifications_schedule_interest_memo,
                    rateText
                )
            )
            val id = scheduleToExecute.execute(
                database,
                memoProcessor,
                automatically = true,
                mutator = { it.date = scheduleToExecute.nextPayDate }
            )
            hadChanges = true
            val interestTransaction = database.transactionDao.get(id)!!
            val transactionNotification =
                ModelFactory.toNotification(database, interestTransaction)!!
            GlobalBus.post(TransactionNotificationPair(null, transactionNotification))
            // Tax payment
            val incomeTax =
                AccountHelper.getValue(account.additionalInfo, Account.INCOME_TAX, .0)
            if (abs(incomeTax) > 1e-6) {
                val taxesTransaction = TransactionFactory
                    .fromScheduledTransaction(scheduledTransaction, database, memoProcessor)
                    .copy(
                        date = taxDateAfter(interestTransaction.date),
                        amount = interest.abs().negate()
                            .multiply(BigDecimal.fromDouble(incomeTax / 100.0))
                            .roundBy(currency.digits),
                        memo = getString(
                            Res.string.notifications_schedule_interest_tax_memo,
                            incomeTax.format(2)
                        )
                    ).apply {
                        this.id = Uuid.new()
                    }
                database.transactionDao.add(taxesTransaction)
                val taxesTransactionNotification =
                    ModelFactory.toNotification(database, taxesTransaction)!!
                GlobalBus.post(TransactionNotificationPair(null, taxesTransactionNotification))
            }

            notifyAutoExecutedInterestTransaction(id, database)
        }
        if (schedules.isNotEmpty()) {
            widgetHelper.updateAllWidgets(updateAccounts = true)
        }
        return hadChanges
    }

    private suspend fun notifyAutoExecutedInterestTransaction(
        id: Uuid,
        database: IMoneyWalletDatabase
    ) {
        val transaction = database.transactionDao.get(id)
        val currency =
            database.currencyDao.getForAccount(transaction!!.accountId) ?: Currency.UNKNOWN
        val preserveDecimals = transactionPreferences.preserveDecimalsFlow.first()
        notifier.notify(
            TransactionEditRoutes.Editor.editDeepLink(id),
            getString(Res.string.notifications_schedule_interest_title),
            getString(
                Res.string.notifications_schedule_interest_message,
                transaction.amount.formatWith(platform, currency, preserveDecimals)
            )
        )
    }

    /**
     * @return True if some notification was issued
     */
    private suspend fun processScheduleNotifications(lastRun: LocalDateTime): Boolean {
        if (!permissionsController.canShowNotifications().first())
            return false

        // Do not process when time is not good
        if (!isTimeForScheduledNotification(1, 0, 0, currentLocalDateTime(), lastRun))
            return false

        val now = currentLocalDateTime()
        val today = now.date.atTime(0, 0)

        // Shifting to one day ahead to get rid of time o day comparison
        val tomorrow = now.date.plus(1, DateTimeUnit.DAY).atTime(0, 0)

        // Shifting to two days ahead to get rid of time o day comparison
        val futureDate = tomorrow.date.plus(2, DateTimeUnit.DAY).atTime(0, 0)

        val todayLocal = currentLocalDateTime().date

        val schedules =
            database.scheduledTransactionDao.getSchedule().filter { it.nextPayDate < futureDate }
        var expiredCount = 0
        var executeCount = 0
        var todayCount = 0
        val messages = HashMap<String, MutableList<String>>()
        val titles = mutableListOf<String>()
        val preserveDecimals = transactionPreferences.preserveDecimalsFlow.first()
        for (schedule in schedules) {
            when {
                schedule.nextPayDate > tomorrow ->
                    ++executeCount

                schedule.nextPayDate > today ->
                    // Today's transaction
                    ++todayCount

                else ->
                    // Expired transaction
                    ++expiredCount
            }

            val currency =
                database.currencyDao.getForAccount(schedule.accountId) ?: Currency.UNKNOWN
            //
            val days = todayLocal.daysUntil(schedule.nextPayDate.date)
            //
            val title = when {
                days < -2 ->
                    // %d days expired
                    getString(Res.string.notifications_schedule_reminder_days_ago, abs(days))

                days == -2 ->
                    getString(Res.string.notifications_schedule_reminder_day_before_yesterday)

                days == -1 ->
                    getString(Res.string.notifications_schedule_reminder_yesterday)

                days == 0 ->
                    getString(Res.string.notifications_schedule_reminder_today)

                days == 1 ->
                    getString(Res.string.notifications_schedule_reminder_tomorrow)

                days == 2 ->
                    getString(Res.string.notifications_schedule_reminder_day_after_tomorrow)

                else ->
                    getString(Res.string.notifications_schedule_reminder_days_later, days)
            }
            val amount = schedule.amount.formatWith(platform, currency, preserveDecimals)
            var list = messages[title]
            if (list == null) {
                list = mutableListOf()
                titles.add(title)
                messages[title] = list
            }
            list.add(amount)
        }
        if (isTimeForScheduledNotification(
                expiredCount,
                executeCount,
                todayCount,
                now,
                lastRun
            ) && messages.isNotEmpty()
        ) {
            val info = ArrayList<String>()
            if (expiredCount > 0) {
                info.add(
                    getString(
                        Res.string.notifications_schedule_reminder_expired_count,
                        expiredCount
                    )
                )
            }
            if (todayCount > 0) {
                info.add(
                    getString(
                        Res.string.notifications_schedule_reminder_today_count,
                        todayCount
                    )
                )
            }
            if (executeCount > 0) {
                info.add(
                    getString(
                        Res.string.notifications_schedule_reminder_execute_count,
                        executeCount
                    )
                )
            }

            val summary = titles.joinToString("; ") { "$it ${messages[it]!!.joinToString(", ")}" }
            notifier.notifyBigText(
                "mwapp://main/schedule",
                getString(Res.string.notifications_schedule_reminder_title),
                info.joinToString(", "),
                summary
            )
            return true
        }

        return false
    }

    internal fun isTimeForScheduledNotification(
        expired: Int,
        execute: Int,
        today: Int,
        currentDateTime: LocalDateTime,
        lastRunDateTime: LocalDateTime
    ): Boolean {
        val currentHour = currentDateTime.hour
        if (expired + execute + today < 0 || currentHour < 7 || currentHour > 21)
            return false

        val anHourAhead = lastRunDateTime.toInstant(UtcOffset.ZERO).plus(1.hours).toLocalDateTime(TimeZone.UTC)
        if (lastRunDateTime != minDateTime
            && anHourAhead > currentDateTime
            && isTheBestForScheduledNotification(expired, execute, today, lastRunDateTime)
        ) {
            //Last time there was notification
            return false
        } else if (isTheBestForScheduledNotification(expired, execute, today, currentDateTime)) {
            //Now fits is half-hour around necessary hour values
            return true
        } else if (lastRunDateTime != minDateTime
            && isNecessaryForScheduledNotification(expired, execute, today, currentDateTime)
            && isNecessaryForScheduledNotification(expired, execute, today, lastRunDateTime)
            && anHourAhead > currentDateTime
        ) //No execution last time, no execution right now, but both times are around necessary hour value
        {
            return true
        }
        return false
    }

    private fun isTheBestForScheduledNotification(
        expired: Int,
        execute: Int,
        today: Int,
        date: LocalDateTime
    ): Boolean {
        val hours = date.hour + date.minute / 60.0
        val limit = 0.5 //30 minutes interval

        return when {
            expired > 0 ->
                //9:00, 12:00, 15:00, 18:00, 21:00
                abs(hours - 9) < limit
                        || abs(hours - 12) < limit
                        || abs(hours - 15) < limit
                        || abs(hours - 18) < limit
                        || abs(hours - 21) < limit

            today > 0 ->
                //12:00, 18:00
                abs(hours - 12) < limit || abs(hours - 18) < limit

            execute > 0 ->
                //12:00
                abs(hours - 12) < limit

            else -> false
        }
    }

    private fun isNecessaryForScheduledNotification(
        expired: Int,
        execute: Int,
        today: Int,
        date: LocalDateTime
    ): Boolean {
        // Getting hours rounding by 30 minutes
        //   18:30 -> 19:00
        //   19:29 -> 19:00
        val hours =
            (date.hour + date.minute / 60.0).roundToInt()

        return when {
            expired > 0 ->
                //9:00, 12:00, 15:00, 18:00, 21:00
                hours == 9 || hours == 12 || hours == 15 || hours == 18 || hours == 21

            today > 0 ->
                //12:00, 15:00, 18:00
                hours == 12 || hours == 18

            execute > 0 ->
                //12:00
                hours == 12

            else -> false
        }
    }
}

// UTC on both sides: a plain +1s on wall-clock time, no DST shifts.
internal fun taxDateAfter(interestDate: LocalDateTime): LocalDateTime =
    interestDate.toInstant(UtcOffset.ZERO).plus(1.seconds).toLocalDateTime(TimeZone.UTC)
