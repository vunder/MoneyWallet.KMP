package ru.alexeystarchikov.moneywallet

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.GridLayoutManager
import com.leinardi.android.speeddial.SpeedDialActionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.databinding.FragmentDashboardBinding
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.recyclerView.dashboard.TileType
import ru.alexeystarchikov.moneywallet.recyclerView.dashboard.TilesAdapter
import ru.alexeystarchikov.moneywallet.viewModels.DashboardViewModel
import java.text.SimpleDateFormat
import java.util.*

class DashboardFragment : FragmentBase(), OnSharedPreferenceChangeListener {
    private val mViewModel: DashboardViewModel by activityViewModels { getAppComponent().viewModelsFactory() }

    private var mCurrency: Currency? = null
    private val mPreferencesChannel = Channel<String>()
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

//        (requireActivity().application as App).appComponent.inject(this)

        PreferenceManager.getDefaultSharedPreferences(requireContext())
            .registerOnSharedPreferenceChangeListener(this)
        lifecycleScope.launchWhenStarted {
            mPreferencesChannel.receiveAsFlow()
                .debounce(800)
                .flowOn(Dispatchers.Main)
                .filter { context != null }
                .collect {
                    val preferences =
                        PreferenceManager.getDefaultSharedPreferences(requireContext())
                    if (preferences.contains("review_total_balance")) {
                        mViewModel.readValues(preferences)
                    } else {
                        mViewModel.updateValues(preferences)
                    }
                    updateView()
                }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mPreferencesChannel.close()
        PreferenceManager.getDefaultSharedPreferences(requireContext())
            .unregisterOnSharedPreferenceChangeListener(this)
    }

    private fun updateView() {
        if (mCurrency == null)
            return

        val calendar = Calendar.getInstance(Locale.getDefault())
        val daily = SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.time)
        val weekly = String.format(
            Locale.getDefault(),
            getString(R.string.review_week_text),
            calendar[Calendar.WEEK_OF_YEAR]
        )
        val monthly = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.time)

        (binding.tilesView.adapter as? TilesAdapter)?.setData(
            mapOf(
                TileType.DailyIncome to daily,
                TileType.DailyExpense to daily,
                TileType.WeeklyIncome to weekly,
                TileType.WeeklyExpense to weekly,
                TileType.MonthlyIncome to monthly,
                TileType.MonthlyExpense to monthly,
            ),
            mapOf(
                TileType.DailyIncome to Pair(mViewModel.mDayIncomeOld, mViewModel.mDayIncome),
                TileType.DailyExpense to Pair(mViewModel.mDayExpenseOld, mViewModel.mDayExpense),
                TileType.WeeklyIncome to Pair(mViewModel.mWeekIncomeOld, mViewModel.mWeekIncome),
                TileType.WeeklyExpense to Pair(mViewModel.mWeekExpenseOld, mViewModel.mWeekExpense),
                TileType.MonthlyIncome to Pair(mViewModel.mMonthIncomeOld, mViewModel.mMonthIncome),
                TileType.MonthlyExpense to Pair(
                    mViewModel.mMonthExpenseOld,
                    mViewModel.mMonthExpense
                ),
                TileType.TotalBalance to Pair(
                    mViewModel.mTotalBalanceOld,
                    mViewModel.mTotalBalance
                ),
            ),
            mCurrency!!
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)

        binding.buttonReviewAddTransaction.inflate(R.menu.menu_review_add_action)
        binding.buttonReviewAddTransaction.setOnActionSelectedListener { actionItem: SpeedDialActionItem ->
            if (mViewModel.noAccounts()) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_create_title)
                    .setMessage(R.string.transaction_cannot_create_without_accounts)
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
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
                R.id.scan_qrcode -> startScanQrCode(requireActivity())
            }
            false
        }

        return binding.root
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)

        updateTilesLayout(newConfig.orientation)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        updateTilesLayout(this.resources.configuration.orientation)

        binding.tilesView.adapter = TilesAdapter()

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.changes.collect {
                    if (mCurrency == null) {
                        val preferences =
                            PreferenceManager.getDefaultSharedPreferences(requireContext())
                        if (preferences.contains("review_total_balance")) {
                            mViewModel.readValues(preferences)
                        } else {
                            mViewModel.updateValues(preferences)
                        }
                        //Reassigning values to avoid animation at startup
                        mViewModel.resetChanges()
                    }
                    mCurrency = it

                    updateView()
                }
            }
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String) {
        if (key.startsWith("review_") && (key.endsWith("_income") || key.endsWith("_expense") || key.endsWith(
                "_balance"
            ))
        ) {
            lifecycleScope.launch { mPreferencesChannel.send(key) }
        }
    }

    private fun updateTilesLayout(orientation: Int) {
        binding.tilesView.layoutManager = GridLayoutManager(
            requireContext(),
            if (orientation == Configuration.ORIENTATION_PORTRAIT) 2 else 2,
            if (orientation == Configuration.ORIENTATION_PORTRAIT) GridLayoutManager.VERTICAL else GridLayoutManager.HORIZONTAL,
            false
        ).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    if (position == 6)
                        return 2
                    return 1
                }
            }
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
