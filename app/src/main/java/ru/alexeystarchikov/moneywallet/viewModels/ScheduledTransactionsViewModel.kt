package ru.alexeystarchikov.moneywallet.viewModels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

@HiltViewModel
class ScheduledTransactionsViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    val mainCurrency = mDatabase.currencyRepo.mainCurrency
    val schedule = combine(
        mDatabase.scheduledTransactionDao.liveScheduleDetails(),
        mDatabase.scheduledTransactionDao.liveScheduleTransferDetails(),
        mDatabase.currencyRepo.observeAll,
        mDatabase.currencyRateDao.latestRates()
    ) { details, otherDetails, currencies, rates ->
        details.filter { it.otherTransaction != null }
            .forEach { item ->
                otherDetails.firstOrNull { o -> o.transaction.otherTransactionId == item.transaction.id }
                    ?.let { otherItem ->
                        item.otherAccount = otherItem.account
                        item.otherReceiver = otherItem.receiver
                        item.otherCategory = otherItem.category
                        item.otherProject = otherItem.project
                    }
            }
        val preserveDecimals = preferenceAccessor.preserveDecimals
        currencies.forEach { it.setPreserveDecimals(preserveDecimals) }
        val mainCurrency = currencies.first { it.isMain }
        details.forEach { item ->
            item.currency =
                currencies.firstOrNull { it.id == item.account?.currencyId }
                    ?: mainCurrency
            item.rate =
                rates.firstOrNull { rate -> rate.parentCurrencyId == item.currency?.id }?.rate
                    ?: 1.0
        }

        details
    }
        .onEach {
            mDatabase.query(
                "SELECT ScheduleID, EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=ScheduleID) FROM ScheduledTransaction WHERE Type<>0",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(0)
                    it.firstOrNull { item -> item.transaction.id == id }?.hasSplits =
                        cursor.getInt(1) > 0
                }
            }
        }

    fun hasNoAccounts() = !mDatabase.accountDao.hasItems()

    fun execute(context: Context, transaction: ScheduledTransactionDetails) {
        viewModelScope.launch {
            transaction.transaction.execute(
                context,
                mDatabase,
                sync = true
            )
        }
    }

    fun skip(transaction: ScheduledTransactionDetails) {
        viewModelScope.launch {
            //Skipping item
            val scheduledSplits =
                mDatabase.scheduledTransactionDao.getSplits(transaction.transaction.id)
            transaction.transaction.skip(mDatabase, transaction.otherTransaction)
            //Updating history
            transaction.transaction.updateHistory(
                mDatabase,
                transaction.otherTransaction,
                scheduledSplits,
                ScheduleEditHistory.Skip,
                increaseTime = false
            )
            if (transaction.transaction.isNothingToExecute()) {
                transaction.transaction.updateHistory(
                    mDatabase,
                    transaction.otherTransaction,
                    scheduledSplits,
                    ScheduleEditHistory.NothingToExecute,
                    increaseTime = true
                )
            }
            GlobalBus.post(
                DataChangeNotification(
                    "ScheduledTransaction",
                    transaction.transaction
                )
            )
        }
    }

    fun postpone(transaction: ScheduledTransactionDetails, date: Date) {
        //Postponing item
        val scheduledSplits =
            mDatabase.scheduledTransactionDao.getSplits(transaction.transaction.id)
        postponeScheduledTransaction(
            transaction.transaction,
            transaction.otherTransaction,
            date
        )
        //Updating history
        transaction.transaction.updateHistory(
            mDatabase,
            transaction.otherTransaction,
            scheduledSplits,
            ScheduleEditHistory.Postpone,
            increaseTime = false
        )
        GlobalBus.post(
            DataChangeNotification(
                "ScheduledTransaction",
                transaction.transaction
            )
        )
    }

    fun delete(transaction: ScheduledTransactionDetails) {
        //Removing items
        val scheduledSplits =
            mDatabase.scheduledTransactionDao.getSplits(transaction.transaction.id)
        transaction.transaction.delete(mDatabase, transaction.otherTransaction)
        //Updating history
        transaction.transaction.updateHistory(
            mDatabase,
            transaction.otherTransaction,
            scheduledSplits,
            ScheduleEditHistory.Delete,
            increaseTime = false
        )
        GlobalBus.post(
            DataChangeNotification(
                "ScheduledTransaction",
                transaction.transaction
            )
        )
    }

    private fun postponeScheduledTransaction(
        model: ScheduledTransaction,
        otherModel: ScheduledTransaction?, nextPayDate: Date
    ) {
        val dao = mDatabase.scheduledTransactionDao
        model.nextPayDate = nextPayDate
        dao.update(model)
        if (otherModel != null) {
            otherModel.nextPayDate = nextPayDate
            dao.update(otherModel)
        }
    }
}
