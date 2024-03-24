package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.brandongogetap.stickyheaders.StickyLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountProjectionBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import java.util.Calendar

@AndroidEntryPoint
class AccountProjectionFragment : FragmentBase() {
    private var _binging: FragmentAccountProjectionBinding? = null
    private val binging get() = _binging!!

    private val viewModel by activityViewModels<AccountProjectionViewModel>()
    private val monthsDebounceFlow = MutableStateFlow<Int?>(null)
    private lateinit var adapter: AccountProjectionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        adapter = AccountProjectionAdapter(
            PreferencesHelper.getTransactionDateFormat(requireContext())
        )
        viewModel.setAccountId(requireArguments().getUUID(AccountProjectionActivity.EXTRA_ACCOUNT_ID))
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binging = FragmentAccountProjectionBinding.inflate(inflater, container, false)
        binging.projectionSlider.setLabelFormatter {
            val length = it.toInt()
            if (length < 11)
                getString(R.string.account_details_projection_months, length + 1)
            else
                getString(R.string.account_details_projection_years, length - 10)
        }
        binging.projectionSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                val length = value.toInt()
                val monthCount = if (length < 12) length + 1 else (length - 10) * 12
                monthsDebounceFlow.update { monthCount }
            }
        }
        binging.schedule.layoutManager = StickyLayoutManager(context, adapter).apply {
            elevateHeaders(false)
        }
        binging.schedule.adapter = adapter

        return binging.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.monthsCount.take(1).collect {
                    binging.projectionSlider.value =
                        if (it < 12) (it - 1).toFloat() else (it / 12.0f) + 10
                }
            }
        }

        lifecycleScope.launch {
            val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
            combine(
                viewModel.schedules,
                viewModel.accountBalance,
                viewModel.currency
            ) { list, accountBalance, currency ->
                list.forEach { x -> x.currency?.setPreserveDecimals(preserveDecimals) }
                val data = list.map {
                    ProjectionModel.ProjectionData(
                        it.transaction.date,
                        it.transaction.amount,
                        it.currency ?: currency,
                        it.account!!.name,
                        it.project?.fullName,
                        it.category?.fullName,
                        it.receiver?.name,
                        it.otherAccount?.name,
                        it.transaction.memo
                    )
                }
                val groups = data.groupBy {
                    Calendar.getInstance().apply {
                        time = it.date
                        resetTime()
                        set(Calendar.DATE, 1)
                    }.time
                }
                var balance = accountBalance
                val projection = groups.map {
                    val amount = it.value.sumOf { x -> x.amount }
                    balance += amount
                    listOf(
                        ProjectionModel.ProjectionHeader(
                            it.key,
                            amount,
                            balance,
                            currency
                        )
                    ) + it.value
                }.flatten()
                projection
            }.collect { adapter.submitList(it) }
        }

        lifecycleScope.launch {
            monthsDebounceFlow
                .filterNotNull()
                .debounce(500)
                .distinctUntilChanged()
                .collect { viewModel.setMonthCount(it) }
        }
    }
}
