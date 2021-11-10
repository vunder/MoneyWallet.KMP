package ru.alexeystarchikov.moneywallet

import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.activity.result.ActivityResult
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.leinardi.android.speeddial.SpeedDialActionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentDashboardBinding
import ru.alexeystarchikov.moneywallet.helpers.AppHelper
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.ScanQRCodeLifecycleObserver
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.processScanResult
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.ReviewType
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class DashboardFragment : Fragment(), OnSharedPreferenceChangeListener {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var mCurrency: Currency? = null
    private var mDayIncome = BigDecimal.ZERO
    private var mDayIncomeOld = BigDecimal.ZERO
    private var mDayExpense = BigDecimal.ZERO
    private var mDayExpenseOld = BigDecimal.ZERO
    private var mWeekIncome = BigDecimal.ZERO
    private var mWeekIncomeOld = BigDecimal.ZERO
    private var mWeekExpense = BigDecimal.ZERO
    private var mWeekExpenseOld = BigDecimal.ZERO
    private var mMonthIncome = BigDecimal.ZERO
    private var mMonthIncomeOld = BigDecimal.ZERO
    private var mMonthExpense = BigDecimal.ZERO
    private var mMonthExpenseOld = BigDecimal.ZERO
    private var mTotalBalance = BigDecimal.ZERO
    private var mTotalBalanceOld = BigDecimal.ZERO
    private val mPreferencesChannel = Channel<String>()
    private var observer: ScanQRCodeLifecycleObserver? = null
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        observer = ScanQRCodeLifecycleObserver(
            requireActivity().activityResultRegistry
        ) { result: ActivityResult ->
            processScanResult(
                requireActivity(),
                result.resultCode,
                result.data
            )
        }
        lifecycle.addObserver(observer!!)
        if (context != null) {
            PreferenceManager.getDefaultSharedPreferences(context)
                .registerOnSharedPreferenceChangeListener(this)
        }
        lifecycleScope.launchWhenStarted {
            mPreferencesChannel.receiveAsFlow()
                .debounce(800)
                .flowOn(Dispatchers.Main)
                .filter { context != null }
                .collect {
                    val preferences = PreferenceManager.getDefaultSharedPreferences(context)
                    if (preferences.contains("review_total_balance")) {
                        readValues(preferences)
                    } else {
                        val dayIncomeOld = mDayIncome
                        val dayExpenseOld = mDayExpense
                        val weekIncomeOld = mWeekIncome
                        val weekExpenseOld = mWeekExpense
                        val monthIncomeOld = mMonthIncome
                        val monthExpenseOld = mMonthExpense
                        val balanceOld = mTotalBalance
                        updateValues()
                        if (preferences.getBoolean("animation", false)) {
                            preferences.edit().remove("animation").apply()
                            mDayIncomeOld = dayIncomeOld
                            mDayExpenseOld = dayExpenseOld
                            mWeekIncomeOld = weekIncomeOld
                            mWeekExpenseOld = weekExpenseOld
                            mMonthIncomeOld = monthIncomeOld
                            mMonthExpenseOld = monthExpenseOld
                            mTotalBalanceOld = balanceOld
                        }
                    }
                    updateView()
                }
        }
    }

    override fun onDestroy() {
        mPreferencesChannel.close()
        super.onDestroy()
    }

    private fun updateValues() {
        if (mCurrency == null) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.review_main_currency_null_title)
                .setMessage(R.string.review_main_currency_null_message)
                .setNegativeButton(R.string.dialog_no, null)
                .setPositiveButton(R.string.dialog_ok) { _, _ ->
                    mDatabase.close()
                    SQLiteDatabase.deleteDatabase(requireContext().getDatabasePath("moneywallet.sqlite"))
                    PreferencesHelper.readyToRestore(context)
                    AppHelper.triggerRebirth(requireContext(), MainActivity::class.java)
                }
                .setCancelable(false)
                .show()
            return
        }
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
        mCurrency!!.setPreserveDecimals(preserveDecimals)
        val calendar = Calendar.getInstance(Locale.getDefault())
        if (preferences.contains("review_last_update_date")) {
            calendar.timeInMillis = preferences.getLong("review_last_update_date", 0)
        } else {
            calendar[1900, 0] = 0
        }
        val reviewHelper = DashboardHelper()
        if (calendar.time.before(reviewHelper.dayStart) ||
            calendar.time.after(reviewHelper.dayEnd) ||
            calendar.time.before(reviewHelper.weekStart) ||
            calendar.time.after(reviewHelper.weekEnd) ||
            calendar.time.before(reviewHelper.monthStart) ||
            calendar.time.after(reviewHelper.monthEnd)
        ) {
            val incomesQuery = StringBuilder()
                .append("SELECT total(\"Transaction\".Amount * (")
                .append(currencyRateStatement)
                .append(")) FROM \"Transaction\" JOIN Account ON AccountID=AccountAccountID WHERE (Date>=?) AND (Date<?) AND (ConsiderBalance=1) AND (OtherTransactionTransactionID IS NULL) AND (Amount > 0)")
            val expensesQuery = StringBuilder()
                .append("SELECT total(\"Transaction\".Amount * (")
                .append(currencyRateStatement)
                .append(")) FROM \"Transaction\" JOIN Account ON AccountID=AccountAccountID WHERE (Date>=?) AND (Date<?) AND (ConsiderBalance=1) AND (OtherTransactionTransactionID IS NULL) AND (Amount < 0)")
            val editor = preferences.edit()
            if (calendar.time.before(reviewHelper.dayStart) || calendar.time.after(reviewHelper.dayEnd)) {
                mDatabase.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.dayStart),
                        DateTypeConverter.toString(reviewHelper.dayEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mDayIncomeOld = mDayIncome
                        mDayIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_day_income", mDayIncome.toString())
                    }
                }
                mDatabase.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.dayStart),
                        DateTypeConverter.toString(reviewHelper.dayEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mDayExpenseOld = mDayExpense
                        mDayExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_day_expense", mDayExpense.toString())
                    }
                }
            }
            if (calendar.time.before(reviewHelper.weekStart) || calendar.time.after(reviewHelper.weekEnd)) {
                mDatabase.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.weekStart),
                        DateTypeConverter.toString(reviewHelper.weekEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mWeekIncomeOld = mWeekIncome
                        mWeekIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_week_income", mWeekIncome.toString())
                    }
                }
                mDatabase.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.weekStart),
                        DateTypeConverter.toString(reviewHelper.weekEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mWeekExpenseOld = mWeekExpense
                        mWeekExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_week_expense", mWeekExpense.toString())
                    }
                }
            }
            if (calendar.time.before(reviewHelper.monthStart) || calendar.time.after(reviewHelper.monthEnd)) {
                mDatabase.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.monthStart),
                        DateTypeConverter.toString(reviewHelper.monthEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mMonthIncomeOld = mMonthIncome
                        mMonthIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_month_income", mMonthIncome.toString())
                    }
                }
                mDatabase.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.monthStart),
                        DateTypeConverter.toString(reviewHelper.monthEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mMonthExpenseOld = mMonthExpense
                        mMonthExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_month_expense", mMonthExpense.toString())
                    }
                }
            }
            //Total amount
            val totalBalanceQuery = "SELECT total(Amount * (" +
                    getCurrencyRateStatementForCurrency("CurrencyCurrencyID", "'now'") +
                    ")) FROM " +
                    "(SELECT AccountAccountID, total(Amount) AS \"Amount\", Account.CurrencyCurrencyID AS CurrencyCurrencyID FROM \"Transaction\" " +
                    "INNER JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID " +
                    "WHERE Account.ConsiderBalance=1 " +
                    "GROUP BY AccountAccountID)"
            mDatabase.query(totalBalanceQuery, null).use { cursor ->
                if (cursor.moveToNext()) {
                    mTotalBalanceOld = mTotalBalance
                    mTotalBalance = BigDecimal.valueOf(cursor.getDouble(0))
                    editor.putString("review_total_balance", mTotalBalance.toString())
                }
            }
            editor.putLong(
                "review_last_update_date",
                Calendar.getInstance(Locale.getDefault()).timeInMillis
            )
                .apply()
        }
        readValues(preferences)
    }

    private fun readValues(preferences: SharedPreferences) {
        mDayIncomeOld = mDayIncome
        mDayIncome = BigDecimal(preferences.getString("review_day_income", "0"))
        mDayExpenseOld = mDayExpense
        mDayExpense = BigDecimal(preferences.getString("review_day_expense", "0"))
        mWeekIncomeOld = mWeekIncome
        mWeekIncome = BigDecimal(preferences.getString("review_week_income", "0"))
        mWeekExpenseOld = mWeekExpense
        mWeekExpense = BigDecimal(preferences.getString("review_week_expense", "0"))
        mMonthIncomeOld = mMonthIncome
        mMonthIncome = BigDecimal(preferences.getString("review_month_income", "0"))
        mMonthExpenseOld = mMonthExpense
        mMonthExpense = BigDecimal(preferences.getString("review_month_expense", "0"))
        mTotalBalanceOld = mTotalBalance
        mTotalBalance = BigDecimal(preferences.getString("review_total_balance", "0"))
    }

    private fun updateView() {
        if (mCurrency == null)
            return

        val interpolator: TimeInterpolator = DecelerateInterpolator()
        val dayIncomeValueAnimator =
            ValueAnimator.ofFloat(mDayIncomeOld.toFloat(), mDayIncome.toFloat())
        dayIncomeValueAnimator.duration = 500
        dayIncomeValueAnimator.interpolator = interpolator
        dayIncomeValueAnimator.addUpdateListener { valueAnimator: ValueAnimator ->
            if (mCurrency != null) {
                val f = valueAnimator.animatedValue as Float
                if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) binding.reviewIncomesDay.text =
                    mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
            }
        }
        dayIncomeValueAnimator.start()
        val dayExpenseValueAnimator =
            ValueAnimator.ofFloat(mDayExpenseOld.toFloat(), mDayExpense.toFloat())
        dayExpenseValueAnimator.duration = 500
        dayExpenseValueAnimator.interpolator = interpolator
        dayExpenseValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
            if (mCurrency != null) {
                val f = valueAnimator1.animatedValue as Float
                if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) binding.reviewExpensesDay.text =
                    mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
            }
        }
        dayExpenseValueAnimator.start()
        val weekIncomeValueAnimator =
            ValueAnimator.ofFloat(mWeekIncomeOld.toFloat(), mWeekIncome.toFloat())
        weekIncomeValueAnimator.duration = 500
        weekIncomeValueAnimator.interpolator = interpolator
        weekIncomeValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
            if (mCurrency != null) {
                val f = valueAnimator1.animatedValue as Float
                if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) binding.reviewIncomesWeek.text =
                    mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
            }
        }
        weekIncomeValueAnimator.start()
        val weekExpenseValueAnimator =
            ValueAnimator.ofFloat(mWeekExpenseOld.toFloat(), mWeekExpense.toFloat())
        weekExpenseValueAnimator.duration = 500
        weekExpenseValueAnimator.interpolator = interpolator
        weekExpenseValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
            if (mCurrency != null) {
                val f = valueAnimator1.animatedValue as Float
                if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) binding.reviewExpensesWeek.text =
                    mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
            }
        }
        weekExpenseValueAnimator.start()
        val monthIncomeValueAnimator =
            ValueAnimator.ofFloat(mMonthIncomeOld.toFloat(), mMonthIncome.toFloat())
        monthIncomeValueAnimator.duration = 500
        monthIncomeValueAnimator.interpolator = interpolator
        monthIncomeValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
            if (mCurrency != null) {
                val f = valueAnimator1.animatedValue as Float
                if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) binding.reviewIncomesMonth.text =
                    mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
            }
        }
        monthIncomeValueAnimator.start()
        val monthExpenseValueAnimator =
            ValueAnimator.ofFloat(mMonthExpenseOld.toFloat(), mMonthExpense.toFloat())
        monthExpenseValueAnimator.duration = 500
        monthExpenseValueAnimator.interpolator = interpolator
        monthExpenseValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
            if (mCurrency != null) {
                val f = valueAnimator1.animatedValue as Float
                if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) binding.reviewExpensesMonth.text =
                    mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
            }
        }
        monthExpenseValueAnimator.start()
        val totalBalanceValueAnimator =
            ValueAnimator.ofFloat(mTotalBalanceOld.toFloat(), mTotalBalance.toFloat())
        totalBalanceValueAnimator.duration = 500
        totalBalanceValueAnimator.interpolator = interpolator
        totalBalanceValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
            if (mCurrency != null) {
                val f = valueAnimator1.animatedValue as Float
                if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) binding.reviewTotalBalance.text =
                    mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
            }
        }
        totalBalanceValueAnimator.start()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)

        val calendar = Calendar.getInstance(Locale.getDefault())
        binding.reviewDayTitle.text =
            SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.time)
        binding.reviewWeekTitle.text = String.format(
            Locale.getDefault(),
            getString(R.string.review_week_text),
            calendar[Calendar.WEEK_OF_YEAR]
        )
        binding.reviewMonthTitle.text =
            SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.time)
        binding.buttonReviewAddTransaction.inflate(R.menu.menu_review_add_action)
        //        speedDialView.setOnChangeListener(new SpeedDialView.OnChangeListener() {
//            @Override
//            public boolean onMainActionSelected() {
//                //Creating regular transaction on click
//                Intent transactionIntent = TransactionActivity.newIntent(getContext());
//                startActivity(transactionIntent);
//                return false;
//            }
//
//            @Override
//            public void onToggleChanged(boolean isOpen) {
//
//            }
//        });
        binding.buttonReviewAddTransaction.setOnActionSelectedListener { actionItem: SpeedDialActionItem ->
            if (!mDatabase.accountDao.hasItems()) {
                if (context != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transaction_create_title)
                        .setMessage(R.string.transaction_cannot_create_without_accounts)
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show()
                }
                return@setOnActionSelectedListener false
            }
            when (actionItem.id) {
                R.id.add_transaction -> {
                    val transactionIntent = TransactionActivity.newIntent(requireContext())
                    startActivity(transactionIntent)
                }
                R.id.add_scheduled_transaction -> {
                    val scheduledTransactionIntent =
                        TransactionActivity.newScheduledIntent(requireContext(), emptyGuid())
                    startActivity(scheduledTransactionIntent)
                }
                R.id.scan_qrcode -> observer!!.scan()
            }
            false
        }
        binding.reviewIncomesDay.setOnClickListener {
            val intent = TransactionListActivity.newIntent(context, ReviewType.DayIncome)
            startActivity(intent)
        }
        binding.reviewExpensesDay.setOnClickListener {
            val intent = TransactionListActivity.newIntent(context, ReviewType.DayExpense)
            startActivity(intent)
        }
        binding.reviewIncomesWeek.setOnClickListener {
            val intent = TransactionListActivity.newIntent(context, ReviewType.WeekIncome)
            startActivity(intent)
        }
        binding.reviewExpensesWeek.setOnClickListener {
            val intent = TransactionListActivity.newIntent(context, ReviewType.WeekExpense)
            startActivity(intent)
        }
        binding.reviewIncomesMonth.setOnClickListener {
            val intent = TransactionListActivity.newIntent(context, ReviewType.MonthIncome)
            startActivity(intent)
        }
        binding.reviewExpensesMonth.setOnClickListener {
            val intent = TransactionListActivity.newIntent(context, ReviewType.MonthExpense)
            startActivity(intent)
        }
        binding.reviewTotalBalance.setOnClickListener {
            val intent = TransactionListActivity.newIntent(context, ReviewType.Total)
            startActivity(intent)
        }

        lifecycleScope.launch {
            mDatabase.currencyDao.mainCurrency()
                .collect {
                    mCurrency = it
                    mCurrency?.setPreserveDecimals(
                        PreferencesHelper.getPreserveDecimals(requireContext())
                    )

                    updateValues()

                    //Reassigning values to avoid animation at startup
                    mDayIncomeOld = mDayIncome
                    mDayExpenseOld = mDayExpense
                    mWeekIncomeOld = mWeekIncome
                    mWeekExpenseOld = mWeekExpense
                    mMonthIncomeOld = mMonthIncome
                    mMonthExpenseOld = mMonthExpense
                    mTotalBalanceOld = mTotalBalance

                    updateView()
                }
        }

        return binding.root
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String) {
        if (key.startsWith("review_") && (key.endsWith("_income") || key.endsWith("_expense") || key.endsWith(
                "_balance"
            ))
        ) {
            mPreferencesChannel.trySend(key)
        }
    }

    companion object {
        fun newInstance(): DashboardFragment {
            val fragment = DashboardFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
