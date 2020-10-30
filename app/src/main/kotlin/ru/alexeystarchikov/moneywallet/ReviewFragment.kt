package ru.alexeystarchikov.moneywallet

import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import androidx.activity.result.ActivityResult
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.leinardi.android.speeddial.SpeedDialActionItem
import com.leinardi.android.speeddial.SpeedDialView
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.Disposable
import io.reactivex.rxjava3.subjects.PublishSubject
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newScheduledIntent
import ru.alexeystarchikov.moneywallet.TransactionListActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.ReviewHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.ScanQRCodeLifecycleObserver
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.processScanResult
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.ReviewType
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class ReviewFragment : Fragment(), OnSharedPreferenceChangeListener {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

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
    private val mPreferencesObservable = PublishSubject.create<String>()
    private var mDisposable: Disposable? = null
    private var observer: ScanQRCodeLifecycleObserver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        observer = ScanQRCodeLifecycleObserver(
                requireActivity().activityResultRegistry,
                { result: ActivityResult -> processScanResult(requireActivity(), result.resultCode, result.data) },
                selectMobileServiceType
        )
        lifecycle.addObserver(observer!!)
        updateValues()
        //Reassigning values to avoid animation at startup
        mDayIncomeOld = mDayIncome
        mDayExpenseOld = mDayExpense
        mWeekIncomeOld = mWeekIncome
        mWeekExpenseOld = mWeekExpense
        mMonthIncomeOld = mMonthIncome
        mMonthExpenseOld = mMonthExpense
        mTotalBalanceOld = mTotalBalance
        if (context != null) {
            PreferenceManager.getDefaultSharedPreferences(context)
                    .registerOnSharedPreferenceChangeListener(this)
        }
        mDisposable = mPreferencesObservable
                .debounce(800, TimeUnit.MILLISECONDS)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe {
                    if (context != null) {
                        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
                        if (preferences.contains("review_total_balance")) {
                            readValues(preferences)
                        } else {
                            updateValues()
                        }
                        updateView(view)
                    }
                }
    }

    override fun onDestroy() {
        super.onDestroy()
        mDisposable!!.dispose()
    }

    private fun updateValues() {
        if (context != null) {
            mCurrency = mDatabase.currencyDao.mainCurrency
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            val preserveDecimals = preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
            mCurrency!!.setPreserveDecimals(preserveDecimals)
            val calendar = Calendar.getInstance(Locale.getDefault())
            if (preferences.contains("review_last_update_date")) {
                calendar.timeInMillis = preferences.getLong("review_last_update_date", 0)
            } else {
                calendar.timeInMillis = preferences.getLong("review_last_update_date", 0)
                calendar[1900, 0] = 0
            }
            val reviewHelper = ReviewHelper()
            if (calendar.time.before(reviewHelper.dayStart) ||
                    calendar.time.after(reviewHelper.dayEnd) ||
                    calendar.time.before(reviewHelper.weekStart) ||
                    calendar.time.after(reviewHelper.weekEnd) ||
                    calendar.time.before(reviewHelper.monthStart) ||
                    calendar.time.after(reviewHelper.monthEnd)) {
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
                    mDatabase.query(incomesQuery.toString(), arrayOf(DateTypeConverter.toString(reviewHelper.dayStart), DateTypeConverter.toString(reviewHelper.dayEnd))).use { cursor ->
                        if (cursor.moveToNext()) {
                            mDayIncomeOld = mDayIncome
                            mDayIncome = BigDecimal.valueOf(cursor.getDouble(0))
                            editor.putString("review_day_income", mDayIncome.toString())
                        }
                    }
                    mDatabase.query(expensesQuery.toString(), arrayOf(DateTypeConverter.toString(reviewHelper.dayStart), DateTypeConverter.toString(reviewHelper.dayEnd))).use { cursor ->
                        if (cursor.moveToNext()) {
                            mDayExpenseOld = mDayExpense
                            mDayExpense = BigDecimal.valueOf(cursor.getDouble(0))
                            editor.putString("review_day_expense", mDayExpense.toString())
                        }
                    }
                }
                if (calendar.time.before(reviewHelper.weekStart) || calendar.time.after(reviewHelper.weekEnd)) {
                    mDatabase.query(incomesQuery.toString(), arrayOf(DateTypeConverter.toString(reviewHelper.weekStart), DateTypeConverter.toString(reviewHelper.weekEnd))).use { cursor ->
                        if (cursor.moveToNext()) {
                            mWeekIncomeOld = mWeekIncome
                            mWeekIncome = BigDecimal.valueOf(cursor.getDouble(0))
                            editor.putString("review_week_income", mWeekIncome.toString())
                        }
                    }
                    mDatabase.query(expensesQuery.toString(), arrayOf(DateTypeConverter.toString(reviewHelper.weekStart), DateTypeConverter.toString(reviewHelper.weekEnd))).use { cursor ->
                        if (cursor.moveToNext()) {
                            mWeekExpenseOld = mWeekExpense
                            mWeekExpense = BigDecimal.valueOf(cursor.getDouble(0))
                            editor.putString("review_week_expense", mWeekExpense.toString())
                        }
                    }
                }
                if (calendar.time.before(reviewHelper.monthStart) || calendar.time.after(reviewHelper.monthEnd)) {
                    mDatabase.query(incomesQuery.toString(), arrayOf(DateTypeConverter.toString(reviewHelper.monthStart), DateTypeConverter.toString(reviewHelper.monthEnd))).use { cursor ->
                        if (cursor.moveToNext()) {
                            mMonthIncomeOld = mMonthIncome
                            mMonthIncome = BigDecimal.valueOf(cursor.getDouble(0))
                            editor.putString("review_month_income", mMonthIncome.toString())
                        }
                    }
                    mDatabase.query(expensesQuery.toString(), arrayOf(DateTypeConverter.toString(reviewHelper.monthStart), DateTypeConverter.toString(reviewHelper.monthEnd))).use { cursor ->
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
                editor.putLong("review_last_update_date", Calendar.getInstance(Locale.getDefault()).timeInMillis)
                        .apply()
            }
            readValues(preferences)
        }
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

    private fun updateView(view: View?) {
        if (view != null) {
            if (mCurrency == null) {
                mCurrency = mDatabase.currencyDao.mainCurrency
                if (context != null) {
                    val preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
                    mCurrency!!.setPreserveDecimals(preserveDecimals)
                }
            }
            if (mCurrency == null) {
                return
            }
            val interpolator: TimeInterpolator = DecelerateInterpolator()
            val dayIncomeTextView = view.findViewById<TextView>(R.id.review_incomes_day)
            val dayIncomeValueAnimator = ValueAnimator.ofFloat(mDayIncomeOld.toFloat(), mDayIncome.toFloat())
            dayIncomeValueAnimator.duration = 500
            dayIncomeValueAnimator.interpolator = interpolator
            dayIncomeValueAnimator.addUpdateListener { valueAnimator: ValueAnimator ->
                if (mCurrency != null) {
                    val f = valueAnimator.animatedValue as Float
                    if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) dayIncomeTextView.text = mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
                }
            }
            dayIncomeValueAnimator.start()
            val dayExpenseTextView = view.findViewById<TextView>(R.id.review_expenses_day)
            val dayExpenseValueAnimator = ValueAnimator.ofFloat(mDayExpenseOld.toFloat(), mDayExpense.toFloat())
            dayExpenseValueAnimator.duration = 500
            dayExpenseValueAnimator.interpolator = interpolator
            dayExpenseValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
                if (mCurrency != null) {
                    val f = valueAnimator1.animatedValue as Float
                    if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) dayExpenseTextView.text = mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
                }
            }
            dayExpenseValueAnimator.start()
            val weekIncomeTextView = view.findViewById<TextView>(R.id.review_incomes_week)
            val weekIncomeValueAnimator = ValueAnimator.ofFloat(mWeekIncomeOld.toFloat(), mWeekIncome.toFloat())
            weekIncomeValueAnimator.duration = 500
            weekIncomeValueAnimator.interpolator = interpolator
            weekIncomeValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
                if (mCurrency != null) {
                    val f = valueAnimator1.animatedValue as Float
                    if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) weekIncomeTextView.text = mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
                }
            }
            weekIncomeValueAnimator.start()
            val weekExpenseTextView = view.findViewById<TextView>(R.id.review_expenses_week)
            val weekExpenseValueAnimator = ValueAnimator.ofFloat(mWeekExpenseOld.toFloat(), mWeekExpense.toFloat())
            weekExpenseValueAnimator.duration = 500
            weekExpenseValueAnimator.interpolator = interpolator
            weekExpenseValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
                if (mCurrency != null) {
                    val f = valueAnimator1.animatedValue as Float
                    if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) weekExpenseTextView.text = mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
                }
            }
            weekExpenseValueAnimator.start()
            val monthIncomeTextView = view.findViewById<TextView>(R.id.review_incomes_month)
            val monthIncomeValueAnimator = ValueAnimator.ofFloat(mMonthIncomeOld.toFloat(), mMonthIncome.toFloat())
            monthIncomeValueAnimator.duration = 500
            monthIncomeValueAnimator.interpolator = interpolator
            monthIncomeValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
                if (mCurrency != null) {
                    val f = valueAnimator1.animatedValue as Float
                    if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) monthIncomeTextView.text = mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
                }
            }
            monthIncomeValueAnimator.start()
            val monthExpenseTextView = view.findViewById<TextView>(R.id.review_expenses_month)
            val monthExpenseValueAnimator = ValueAnimator.ofFloat(mMonthExpenseOld.toFloat(), mMonthExpense.toFloat())
            monthExpenseValueAnimator.duration = 500
            monthExpenseValueAnimator.interpolator = interpolator
            monthExpenseValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
                if (mCurrency != null) {
                    val f = valueAnimator1.animatedValue as Float
                    if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) monthExpenseTextView.text = mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
                }
            }
            monthExpenseValueAnimator.start()
            val totalBalanceTextView = view.findViewById<TextView>(R.id.review_total_balance)
            val totalBalanceValueAnimator = ValueAnimator.ofFloat(mTotalBalanceOld.toFloat(), mTotalBalance.toFloat())
            totalBalanceValueAnimator.duration = 500
            totalBalanceValueAnimator.interpolator = interpolator
            totalBalanceValueAnimator.addUpdateListener { valueAnimator1: ValueAnimator ->
                if (mCurrency != null) {
                    val f = valueAnimator1.animatedValue as Float
                    if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f)) totalBalanceTextView.text = mCurrency!!.amountToText(BigDecimal.valueOf(f.toDouble()))
                }
            }
            totalBalanceValueAnimator.start()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_review, container, false)
        val calendar = Calendar.getInstance(Locale.getDefault())
        (view.findViewById<View>(R.id.review_day_title) as TextView).text = SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.time)
        (view.findViewById<View>(R.id.review_week_title) as TextView).text = String.format(Locale.getDefault(), getString(R.string.review_week_text), calendar[Calendar.WEEK_OF_YEAR])
        (view.findViewById<View>(R.id.review_month_title) as TextView).text = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.time)
        val speedDialView: SpeedDialView = view.findViewById(R.id.button_review_add_transaction)
        speedDialView.inflate(R.menu.menu_review_add_action)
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
        speedDialView.setOnActionSelectedListener { actionItem: SpeedDialActionItem ->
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
                    val transactionIntent = newIntent(context)
                    startActivity(transactionIntent)
                }
                R.id.add_scheduled_transaction -> {
                    val scheduledTransactionIntent = newScheduledIntent(context, 0)
                    startActivity(scheduledTransactionIntent)
                }
                R.id.scan_qrcode -> observer!!.scan()
            }
            false
        }
        view.findViewById<View>(R.id.review_incomes_day).setOnClickListener {
            val intent = newIntent(context, ReviewType.DayIncome)
            startActivity(intent)
        }
        view.findViewById<View>(R.id.review_expenses_day).setOnClickListener {
            val intent = newIntent(context, ReviewType.DayExpense)
            startActivity(intent)
        }
        view.findViewById<View>(R.id.review_incomes_week).setOnClickListener {
            val intent = newIntent(context, ReviewType.WeekIncome)
            startActivity(intent)
        }
        view.findViewById<View>(R.id.review_expenses_week).setOnClickListener {
            val intent = newIntent(context, ReviewType.WeekExpense)
            startActivity(intent)
        }
        view.findViewById<View>(R.id.review_incomes_month).setOnClickListener {
            val intent = newIntent(context, ReviewType.MonthIncome)
            startActivity(intent)
        }
        view.findViewById<View>(R.id.review_expenses_month).setOnClickListener {
            val intent = newIntent(context, ReviewType.MonthExpense)
            startActivity(intent)
        }
        view.findViewById<View>(R.id.review_total_balance).setOnClickListener {
            val intent = newIntent(context, ReviewType.Total)
            startActivity(intent)
        }
        view.findViewById<View>(R.id.review_total_balance)
        updateView(view)
        return view
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String) {
        if (key.startsWith("review_") && (key.endsWith("_income") || key.endsWith("_expense") || key.endsWith("_balance"))) {
            mPreferencesObservable.onNext(key)
        }
    }

    companion object {
        fun newInstance(): ReviewFragment {
            val fragment = ReviewFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
