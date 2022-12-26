package ru.alexeystarchikov.moneywallet

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.GridLayoutManager
import com.leinardi.android.speeddial.SpeedDialActionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentDashboardBinding
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.recyclerView.dashboard.TileType
import ru.alexeystarchikov.moneywallet.recyclerView.dashboard.TilesAdapter
import ru.alexeystarchikov.moneywallet.viewModels.DashboardViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ViewModelFactory
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class DashboardFragment : FragmentBase(), OnSharedPreferenceChangeListener {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var _viewModelFactory: ViewModelFactory

    private lateinit var _viewModel: DashboardViewModel

    private var mCurrency: Currency? = null
    private val mPreferencesChannel = Channel<String>()
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)

        _viewModel =
            ViewModelProvider(requireActivity(), _viewModelFactory)[DashboardViewModel::class.java]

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
                        _viewModel.readValues(preferences)
                    } else {
                        _viewModel.updateValues(preferences)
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
                TileType.DailyIncome to Pair(_viewModel._dayIncomeOld, _viewModel._dayIncome),
                TileType.DailyExpense to Pair(_viewModel._dayExpenseOld, _viewModel._dayExpense),
                TileType.WeeklyIncome to Pair(_viewModel._weekIncomeOld, _viewModel._weekIncome),
                TileType.WeeklyExpense to Pair(_viewModel._weekExpenseOld, _viewModel._weekExpense),
                TileType.MonthlyIncome to Pair(_viewModel._monthIncomeOld, _viewModel._monthIncome),
                TileType.MonthlyExpense to Pair(
                    _viewModel._monthExpenseOld,
                    _viewModel._monthExpense
                ),
                TileType.TotalBalance to Pair(
                    _viewModel._totalBalanceOld,
                    _viewModel._totalBalance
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
                _viewModel.changes.collect {
                    if (mCurrency == null) {
                        val preferences =
                            PreferenceManager.getDefaultSharedPreferences(requireContext())
                        if (preferences.contains("review_total_balance")) {
                            _viewModel.readValues(preferences)
                        } else {
                            _viewModel.updateValues(preferences)
                        }
                        //Reassigning values to avoid animation at startup
                        _viewModel.resetChanges()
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
