package ru.alexeystarchikov.moneywallet

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutManager
import android.os.Build
import android.os.Bundle
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.onScanActivityResult
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.ShortcutsHelper
import java.math.BigDecimal
import java.util.Date
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class TransactionActivity : SingleFragmentActivity() {
    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val shortcutId = intent.extras?.getString(ShortcutsHelper.ID)
            if (!shortcutId.isNullOrBlank()) {
                getSystemService(ShortcutManager::class.java)?.reportShortcutUsed(shortcutId)
            }
        }
    }

    override fun createFragment(): Fragment {
        setResult(Activity.RESULT_OK)
        var transactionId = emptyGuid()
        var isSchedule = false
        var scheduleTransaction = false
        var isDuplicate = false
        var accountId: UUID = emptyGuid()
        var isExecute = false
        var date: Date? = null
        if (intent != null && intent.extras != null) {
            val extras = intent.extras
            if (extras!!.containsKey(EXTRA_DATE) && extras.containsKey(EXTRA_AMOUNT)) {
                return TransactionFragment.newInstance(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                        extras.getSerializable(EXTRA_DATE, Date::class.java)
                    else
                        extras.getSerializable(EXTRA_DATE) as? Date,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                        extras.getSerializable(EXTRA_AMOUNT, BigDecimal::class.java)
                    else
                        extras.getSerializable(EXTRA_AMOUNT) as? BigDecimal,
                    extras.getString(EXTRA_RECEIPT_INFO, null)
                )
            } else {
                transactionId = if (extras.containsKey(EXTRA_TRANSACTION_ID)) extras.getUUID(
                    EXTRA_TRANSACTION_ID
                ) else extras.getUUID(EXTRA_SCHEDULED_TRANSACTION_ID)
                isSchedule = extras.containsKey(EXTRA_SCHEDULED_TRANSACTION_ID)
                isDuplicate = extras.getBoolean(EXTRA_DUPLICATE, false)
                scheduleTransaction = extras.getBoolean(EXTRA_SCHEDULE, false)
                if (extras.containsKey(EXTRA_ACCOUNT_ID)) {
                    accountId = extras.getUUID(EXTRA_ACCOUNT_ID)
                }
                isExecute = extras.getBoolean(EXTRA_EDIT_AND_EXECUTE, false)
                if (extras.containsKey(EXTRA_DATE)) date =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                        extras.getSerializable(EXTRA_DATE, Date::class.java)
                    else
                        extras.getSerializable(EXTRA_DATE) as? Date
            }
        }
        return TransactionFragment.newInstance(
            transactionId,
            isSchedule,
            isDuplicate,
            scheduleTransaction,
            accountId,
            isExecute,
            date
        )
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        // HMS Scan Kit result for QR-code scan
        onScanActivityResult(this, requestCode, resultCode, data, preferenceAccessor.isProVersion)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        (supportFragmentManager.findFragmentById(R.id.fragment_container) as? TransactionFragment)
            ?.let {
                it.onNewIntent(intent)
                it.processQRCodeScanResult(intent?.extras?.getString(EXTRA_RECEIPT_INFO) ?: "")
            }
    }

    companion object {
        private val EXTRA_TRANSACTION_ID = TransactionActivity::class.java.name + ".TRANSACTION_ID"
        private val EXTRA_SCHEDULED_TRANSACTION_ID =
            TransactionActivity::class.java.name + ".SCHEDULED_TRANSACTION_ID"
        private val EXTRA_DUPLICATE = TransactionActivity::class.java.name + ".DUPLICATE"
        private val EXTRA_SCHEDULE = TransactionActivity::class.java.name + ".SCHEDULE"
        private val EXTRA_EDIT_AND_EXECUTE =
            TransactionActivity::class.java.name + ".EDIT_AND_EXECUTE"
        private val EXTRA_DATE = TransactionActivity::class.java.name + ".DATE"
        private val EXTRA_AMOUNT = TransactionActivity::class.java.name + ".AMOUNT"
        val EXTRA_ACCOUNT_ID = TransactionActivity::class.java.name + ".ACCOUNT_ID"
        val EXTRA_RECEIPT_INFO = TransactionActivity::class.java.name + ".RECEIPT_INFO"

        fun newIntentForAccount(packageContext: Context, accountId: UUID): Intent {
            val intent = newIntent(packageContext)
            intent.putUUID(EXTRA_ACCOUNT_ID, accountId)
            return intent
        }

        fun newIntent(
            packageContext: Context,
            transactionId: UUID = emptyGuid(),
            duplicate: Boolean = false,
            schedule: Boolean = false
        ): Intent =
            Intent(
                packageContext, TransactionActivity::
                class.java
            ).apply {
                putUUID(EXTRA_TRANSACTION_ID, transactionId)
                putExtra(EXTRA_DUPLICATE, duplicate)
                putExtra(EXTRA_SCHEDULE, schedule)
            }

        fun newIntent(
            packageContext: Context,
            date: Date?,
            amount: BigDecimal?,
            receiptInfo: String?
        ): Intent {
            val intent = newIntent(packageContext, emptyGuid())
            intent.putExtra(EXTRA_DATE, date)
            intent.putExtra(EXTRA_AMOUNT, amount)
            intent.putExtra(EXTRA_RECEIPT_INFO, receiptInfo)
            return intent
        }

        fun newScheduledIntent(packageContext: Context, date: Date?): Intent {
            return newScheduledIntent(packageContext, emptyGuid(), false, date)
        }

        fun newScheduledIntent(
            packageContext: Context,
            scheduledTransactionId: UUID,
            duplicate: Boolean = false,
            date: Date? = null
        ): Intent {
            val intent = Intent(packageContext, TransactionActivity::class.java)
            intent.putUUID(EXTRA_SCHEDULED_TRANSACTION_ID, scheduledTransactionId)
            intent.putExtra(EXTRA_DUPLICATE, duplicate)
            if (date != null) intent.putExtra(EXTRA_DATE, date)
            return intent
        }

        fun newScheduleExecuteIntent(
            packageContext: Context,
            scheduledTransactionId: UUID
        ): Intent {
            val intent = Intent(packageContext, TransactionActivity::class.java)
            intent.putUUID(EXTRA_SCHEDULED_TRANSACTION_ID, scheduledTransactionId)
            intent.putExtra(EXTRA_EDIT_AND_EXECUTE, true)
            return intent
        }
    }
}
