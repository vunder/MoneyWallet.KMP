package ru.alexeystarchikov.moneywallet.preferences

import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.preference.PreferenceDialogFragmentCompat
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.databinding.DialogPrefClearDatabaseBinding
import ru.alexeystarchikov.moneywallet.helpers.AppHelper.triggerRebirth
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.disableSync
import java.util.*
import javax.inject.Inject

class DatabaseResetPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var _binding: DialogPrefClearDatabaseBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    override fun onBindDialogView(dialogView: View) {
        super.onBindDialogView(dialogView)
        _binding = DialogPrefClearDatabaseBinding.bind(dialogView!!)
        binding.allData.setOnCheckedChangeListener { _, _ -> updateState() }
        binding.accounts.setOnCheckedChangeListener { _, isChecked ->
            accountsChanged(isChecked)
            updateState()
        }
        binding.accountGroups.setOnCheckedChangeListener { _, _ -> updateState() }
        binding.transactions.setOnCheckedChangeListener { _, _ ->
            transactionsChanged()
            updateState()
        }
        binding.transactionImages.setOnCheckedChangeListener { _, _ -> updateState() }
        binding.transactionReceivers.setOnCheckedChangeListener { _, _ -> updateState() }
        binding.transactionCategories.setOnCheckedChangeListener { _, isChecked ->
            transactionCategoriesChanged(isChecked)
            updateState()
        }
        binding.transactionProjects.setOnCheckedChangeListener { _, _ -> updateState() }
        binding.schedule.setOnCheckedChangeListener { _, _ -> updateState() }
        binding.budgets.setOnCheckedChangeListener { _, _ -> updateState() }
        binding.currencies.setOnCheckedChangeListener { _, isChecked ->
            currenciesChanged(isChecked)
            updateState()
        }
        val preference = preference
        if (preference is DatabaseResetPreference) {
            currentState = preference.value
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDialogClosed(positiveResult: Boolean) {
        if (!positiveResult || currentState.isNullOrBlank())
            return

        binding.progressBar.visibility = View.VISIBLE

        PreferencesHelper.setAutoSyncEnabled(requireContext(), false)
        PreferencesHelper.setSyncEnabled(requireContext(), false)
        if (binding.allData.isChecked) {
            mDatabase.close()
            if (context != null) {
                SQLiteDatabase.deleteDatabase(requireContext().getDatabasePath("moneywallet.sqlite"))
            }
        } else {
            try {
                DatabaseHelper.DbHelper(requireContext(), requireContext().getDatabasePath("moneywallet.sqlite").path, null, DB_VERSION)
                    .use { it.disableSync() }
            } catch (e: Exception) {
                CrashesHelper.logError(e, "DatabaseResetPreferenceDialogFragmentCompat.deprovision")
            }

            val db = mDatabase.openHelper.writableDatabase
            db.beginTransaction()
            if (binding.budgets.isChecked) {
                clearTable(db, "BudgetCategory")
                clearTable(db, "BudgetAccount")
                clearTable(db, "BudgetProject")
                clearTable(db, "BudgetReceiver")
                clearTable(db, "Budget")
            }
            if (binding.transactionCategories.isChecked || binding.transactionProjects.isChecked || binding.transactionReceivers.isChecked) {
                if (!binding.transactions.isChecked) {
                    val sb = StringBuilder()
                    if (binding.transactionCategories.isChecked) {
                        sb.append("CategoryCategoryID=NULL")
                    }
                    if (binding.transactionProjects.isChecked) {
                        if (sb.isNotEmpty()) {
                            sb.append(", ")
                        }
                        sb.append("ProjectProjectID=NULL")
                    }
                    if (sb.isNotEmpty()) {
                        db.execSQL(String.format("Update Split SET %s", sb.toString()))
                    }
                    if (binding.transactionReceivers.isChecked) {
                        if (sb.isNotEmpty()) {
                            sb.append(", ")
                        }
                        sb.append("ReceiverReceiverID=NULL")
                    }
                    db.execSQL(String.format("Update `Transaction` SET %s", sb.toString()))
                }
                if (binding.schedule.isChecked) {
                    val sb = StringBuilder()
                    if (binding.transactionCategories.isChecked) {
                        sb.append("CategoryCategoryID=NULL")
                    }
                    if (binding.transactionProjects.isChecked) {
                        if (sb.isNotEmpty()) {
                            sb.append(", ")
                        }
                        sb.append("ProjectProjectID=NULL")
                    }
                    if (sb.isNotEmpty()) {
                        db.execSQL(String.format("Update ScheduledSplit SET %s", sb.toString()))
                    }
                    if (binding.transactionReceivers.isChecked) {
                        if (sb.isNotEmpty()) {
                            sb.append(", ")
                        }
                        sb.append("ReceiverReceiverID=NULL")
                    }
                    db.execSQL(String.format("Update ScheduledTransaction SET %s", sb.toString()))
                }
            }
            if (binding.transactionReceivers.isChecked) {
                clearTable(db, "Receiver")
            }
            if (binding.transactionCategories.isChecked) {
                db.execSQL("UPDATE Category SET ParentCategoryCategoryID=NULL")
                clearTable(db, "Category")
            }
            if (binding.transactionProjects.isChecked) {
                db.execSQL("UPDATE Project SET ParentProjectProjectID=NULL")
                clearTable(db, "Project")
            }
            if (binding.transactions.isChecked) {
                clearTable(db, "TransactionImage")
                clearTable(db, "TransactionLocation")
                clearTable(db, "Split")
                db.execSQL("UPDATE `Transaction` SET OtherTransactionTransactionID=NULL")
                clearTable(db, "Transaction")
            } else {
                if (binding.transactionImages.isChecked) {
                    clearTable(db, "TransactionImage")
                }
            }
            if (binding.schedule.isChecked) {
                clearTable(db, "HistoryScheduledSplit")
                db.execSQL("UPDATE HistoryScheduledTransaction SET OtherTransactionHistoryScheduleID=NULL, ParentScheduledTransactionID=NULL")
                clearTable(db, "HistoryScheduledTransaction")
                clearTable(db, "ScheduledSplit")
                db.execSQL("UPDATE ScheduledTransaction SET OtherTransactionScheduleID=NULL")
                clearTable(db, "ScheduledTransaction")
            }
            if (binding.accountGroups.isChecked) {
                clearTable(db, "AccountGroupPair")
                clearTable(db, "AccountsGroup")
            }
            if (binding.accounts.isChecked) {
                clearTable(db, "Account")
            }
            if (binding.currencies.isChecked) {
                clearTable(db, "CurrencyRate")
                clearTable(db, "Currency")
            }
            if (binding.transactions.isChecked && !binding.accounts.isChecked) {
                db.execSQL("UPDATE Account SET Balance=NULL;")
            }
            if (binding.transactions.isChecked || binding.budgets.isChecked) {
                db.execSQL("UPDATE Budget SET Balance=NULL,BalanceLastUpdate=NULL;")
            }
            db.endTransaction()
            db.execSQL("VACUUM;")
        }
        PreferencesHelper.readyToRestore(requireContext())
        triggerRebirth(requireContext(), MainActivity::class.java)
        Toast.makeText(context,
                R.string.prefs_database_reset_complete,
                Toast.LENGTH_LONG
        ).show()
        val preference = preference
        if (preference is DatabaseResetPreference) {
            val value = currentState!!
            if (preference.callChangeListener(value)) {
                preference.value = value
            }
        }
    }

    private fun clearTable(db: SupportSQLiteDatabase, tableName: String) {
        db.execSQL(String.format("DELETE FROM `%s`", tableName))
        db.query("SELECT * FROM sqlite_sequence WHERE name=?", arrayOf<Any>(tableName)).use { cursor -> if (cursor.moveToNext()) db.execSQL("UPDATE sqlite_sequence SET seq=0 WHERE name=?", arrayOf<Any>(tableName)) else db.execSQL("INSERT INTO sqlite_sequence (name, seq) VALUES (?, 0)", arrayOf<Any>(tableName)) }
    }

    private fun accountsChanged(flag: Boolean) {
        if (flag) {
            binding.accountGroups.isChecked = true
            binding.transactions.isChecked = true
            binding.schedule.isChecked = true
        }
    }

    private fun transactionsChanged() {
        binding.transactionImages.isChecked = true
    }

    private fun transactionCategoriesChanged(flag: Boolean) {
        if (flag) {
            binding.budgets.isChecked = true
        }
    }

    private fun currenciesChanged(flag: Boolean) {
        if (flag) {
            binding.accounts.isChecked = true
        }
    }

    private fun updateState() {
        binding.accounts.isEnabled = !binding.allData.isChecked && !binding.currencies.isChecked
        val accountDependencies = !binding.allData.isChecked && !binding.accounts.isChecked
        binding.accountGroups.isEnabled = accountDependencies
        binding.transactions.isEnabled = accountDependencies
        binding.transactionImages.isEnabled = !binding.transactions.isChecked && !binding.allData.isChecked
        binding.transactionReceivers.isEnabled = !binding.allData.isChecked
        binding.transactionCategories.isEnabled = !binding.allData.isChecked
        binding.transactionProjects.isEnabled = !binding.allData.isChecked
        binding.schedule.isEnabled = accountDependencies
        val budgetDependencies = !binding.allData.isChecked && !binding.transactionCategories.isChecked && !binding.transactionProjects.isChecked && !binding.transactionReceivers.isChecked && !binding.accounts.isChecked
        binding.budgets.isEnabled = budgetDependencies
        binding.currencies.isEnabled = !binding.allData.isChecked
        val d = dialog as AlertDialog?
        if (d != null) {
            val button = d.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                val enabled = binding.allData.isChecked || (binding.accounts.isChecked || binding.accountGroups.isChecked || binding.transactions.isChecked
                        || binding.transactionImages.isChecked || binding.transactionReceivers.isChecked || binding.transactionCategories.isChecked
                        || binding.transactionProjects.isChecked || binding.schedule.isChecked || binding.budgets.isChecked
                        || binding.currencies.isChecked)
                button.isEnabled = enabled
            }
        }
    }

    private var currentState: String?
        get() {
            val checked: MutableSet<String?> = HashSet()
            if (binding.allData.isChecked) checked.add(DELETE_ALL_DATA)
            if (binding.accounts.isChecked) checked.add(DELETE_ACCOUNTS)
            if (binding.accountGroups.isChecked) checked.add(DELETE_GROUP_OF_ACCOUNTS)
            if (binding.transactions.isChecked) checked.add(DELETE_TRANSACTIONS)
            if (binding.transactionImages.isChecked) checked.add(DELETE_IMAGES)
            if (binding.transactionReceivers.isChecked) checked.add(DELETE_RECEIVERS)
            if (binding.transactionCategories.isChecked) checked.add(DELETE_CATEGORIES)
            if (binding.transactionProjects.isChecked) checked.add(DELETE_PROJECTS)
            if (binding.schedule.isChecked) checked.add(DELETE_SCHEDULED_TRANSACTION)
            if (binding.budgets.isChecked) checked.add(DELETE_BUDGETS)
            if (binding.currencies.isChecked) checked.add(DELETE_CURRENCIES)
            return checked.joinToString(",")
        }
        private set(value) {
            val checked: Set<String> = HashSet(value?.split(",".toRegex()) ?: emptySet())
            binding.allData.isChecked = checked.isEmpty() || checked.contains(DELETE_ALL_DATA)
            binding.accounts.isChecked = checked.isEmpty() || checked.contains(DELETE_ACCOUNTS)
            binding.accountGroups.isChecked = checked.isEmpty() || checked.contains(DELETE_GROUP_OF_ACCOUNTS)
            binding.transactions.isChecked = checked.isEmpty() || checked.contains(DELETE_TRANSACTIONS)
            binding.transactionImages.isChecked = checked.isEmpty() || checked.contains(DELETE_IMAGES)
            binding.transactionReceivers.isChecked = checked.isEmpty() || checked.contains(DELETE_RECEIVERS)
            binding.transactionCategories.isChecked = checked.isEmpty() || checked.contains(DELETE_CATEGORIES)
            binding.transactionProjects.isChecked = checked.isEmpty() || checked.contains(DELETE_PROJECTS)
            binding.schedule.isChecked = checked.isEmpty() || checked.contains(DELETE_SCHEDULED_TRANSACTION)
            binding.budgets.isChecked = checked.isEmpty() || checked.contains(DELETE_BUDGETS)
            binding.currencies.isChecked = checked.isEmpty() || checked.contains(DELETE_CURRENCIES)
        }

    companion object {
        private const val DELETE_ALL_DATA = "DeleteAllData"
        private const val DELETE_ACCOUNTS = "DeleteAccounts"
        private const val DELETE_GROUP_OF_ACCOUNTS = "DeleteGroupOfAccounts"
        private const val DELETE_TRANSACTIONS = "DeleteTransactions"
        private const val DELETE_RECEIVERS = "DeleteReceivers"
        private const val DELETE_CATEGORIES = "DeleteCategories"
        private const val DELETE_PROJECTS = "DeleteProjects"
        private const val DELETE_SCHEDULED_TRANSACTION = "DeleteScheduledTransactions"
        private const val DELETE_BUDGETS = "DeleteBudgets"
        private const val DELETE_CURRENCIES = "DeleteCurrencies"
        private const val DELETE_IMAGES = "DeleteImages"
        fun newInstance(key: String?): DatabaseResetPreferenceDialogFragmentCompat {
            val fragment = DatabaseResetPreferenceDialogFragmentCompat()
            val b = Bundle(1)
            b.putString(ARG_KEY, key)
            fragment.arguments = b
            return fragment
        }
    }
}
