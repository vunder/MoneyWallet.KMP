package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentBudgetListBinding
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.math.BigDecimal

@AndroidEntryPoint
class BudgetListFragment : ComposableFragmentBase() {
    private val mViewModel: BudgetsViewModel by activityViewModels()

    private var mAdapter: BudgetAdapter? = null

    private var _binding: FragmentBudgetListBinding? = null
    private val binding get() = _binding!!
    private val mEventsReceiver = EventsReceiver()
    private val mNotificationsFlow = MutableSharedFlow<String>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentBudgetListBinding.inflate(inflater, container, false)

        binding.budgetRecyclerView.layoutManager = LinearLayoutManager(context)
        lifecycleScope.launch {
            mViewModel.mainCurrency
                .collect { mainCurrency ->
                    mainCurrency.setPreserveDecimals(
                        PreferencesHelper.getPreserveDecimals(
                            requireContext()
                        )
                    )
                    mAdapter = BudgetAdapter(
                        mainCurrency,
                        PreferencesHelper.getTransactionDateFormat(requireContext()),
                        ::budgetClick
                    ) { budget ->
                        requireActivity().supportFragmentManager.let {
                            BudgetMenuBottomSheetFragment.newInstance(budget).apply {
                                onEdit = ::edit
                                onDelete = ::delete
                                show(it, tag)
                            }
                        }
                    }
                    binding.budgetRecyclerView.adapter = mAdapter
                }
        }
        binding.buttonAdd.setOnClickListener {
            val budgetIntent = BudgetActivity.newIntent(context, emptyGuid())
            startActivity(budgetIntent)
        }

        return super.onCreateView(inflater, container, savedInstanceState)
        return binding.root
    }

    @Composable
    override fun ComposableContent() {
        Scaffold(
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    val budgetIntent = BudgetActivity.newIntent(context, emptyGuid())
                    startActivity(budgetIntent)
                }) {
                    Icon(Icons.Default.Add, "")
                }
            }
        ) { innerPaddings ->
            val budgets by mViewModel.budgets.collectAsState()
            val mainCurrency by mViewModel.mainCurrency.collectAsState()

            LazyColumn(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxSize()
            ) {
                if (budgets.isEmpty())
                    item { NoBudgetsText() }

                items(items = budgets, key = { it.id }) {
                    BudgetItem(budget = it)
                }
            }
        }
    }

    @Composable
    fun NoBudgetsText() {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 50.dp),
            text = stringResource(id = R.string.budget_no_budgets),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displaySmall
        )
    }

    @Composable
    fun BudgetItem(budget: Budget) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {  }
                .padding(16.dp)
        ) {
            Text(
                text = "${budget.startDate}-${budget.endDate}",
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = budget.name,
                style = MaterialTheme.typography.headlineMedium
            )
//            val progress = (it.balance ?: BigDecimal.ZERO).divide(it.limit).abs().toFloat()
            val progress = 37.15f
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                progress = progress / 100f
            )
            Text(
                modifier = Modifier.padding(top = 5.dp),
                text = String.format("%.2f%%", progress),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mEventsReceiver
//            .bindLifecycle(this)
            .subscribe<SyncNotification> {
                if (it.tableName == "Budget")
                    mNotificationsFlow.emit(it.tableName)
            }

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                merge(
                    flowOf("Budget"),
                    mNotificationsFlow
                )
                    .flatMapLatest { mViewModel.budgets }
                    .collect { budgets ->
                        for (budget in budgets) {
                            val budgetTypeHelper = BudgetTypeHelper(
                                budget.type,
                                budget.startDate,
                                budget.endDate
                            )
                            if (budget.lastUpdate != null && budget.lastUpdate!! < budgetTypeHelper.dateStart) {
                                withContext(Dispatchers.IO) {
                                    mViewModel.updateBalance(budget)
                                }
                                return@collect
                            }
                        }
                        mAdapter?.setData(budgets)
                        binding.noBudgets.visibility =
                            if (budgets.isNotEmpty()) View.GONE else View.VISIBLE
                    }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun budgetClick(view: View, budget: Budget) {
        val intent = BudgetDetailsActivity.newIntent(requireContext(), budget.id)
        // defining transition animation
        val activityOptions = ActivityOptionsCompat.makeSceneTransitionAnimation(
            requireActivity(),
            androidx.core.util.Pair(view.findViewById(R.id.budget_name), "name"),
            androidx.core.util.Pair(view.findViewById(R.id.budget_period), "period"),
            androidx.core.util.Pair(view.findViewById(R.id.budget_limit), "limit"),
            androidx.core.util.Pair(view.findViewById(R.id.budget_balance), "balance"),
            androidx.core.util.Pair(view.findViewById(R.id.budget_percent), "percent"),
//            androidx.core.util.Pair(view.findViewById(R.id.budget_progress), "progress")
        )
        startActivity(intent, activityOptions.toBundle())
    }

    private fun edit(budget: Budget) {
        val budgetIntent = BudgetActivity.newIntent(context, budget.id)
        startActivity(budgetIntent)
    }

    private fun delete(budget: Budget) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.budget_delete_title)
            .setMessage(getString(R.string.budget_delete_message, budget.name))
            .setCancelable(true)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.budget_delete_button_yes) { _, _ ->
                mViewModel.delete(budget)
            }
            .show()
    }

    companion object {
        fun newInstance(): BudgetListFragment {
            val fragment = BudgetListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
