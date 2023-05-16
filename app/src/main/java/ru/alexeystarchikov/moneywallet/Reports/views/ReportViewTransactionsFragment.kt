package ru.alexeystarchikov.moneywallet.Reports.views

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportItemTransaction
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewTransactionsBinding

class ReportViewTransactionsFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewTransactionsBinding? = null
    private val binding get() = _binding!!
    private var adapter: TransactionAdapter? = null
    private lateinit var job: Job
    private val editTransactionObserver =
        registerForActivityResult(CalendarViewFragment.TransactionEditActivityContract()) { changed ->
            if (changed)
                viewModel.forceRefresh()
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewTransactionsBinding.inflate(inflater, container, false)

        binding.listTransactions.layoutManager = LinearLayoutManager(context)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.selectedChartItem().collect { chartItem ->
                    val query =
                        (viewModel as ReportItemTransaction).createTransactionsQuery(chartItem)
                    binding.listTransactions.visibility = View.VISIBLE
                    if (::job.isInitialized)
                        job.cancel()
                    job = Job()
                    if (adapter == null) {
                        adapter = TransactionAdapter(
                            requireContext(),
                            database,
                            database.transactionDao.getTransactions(query),
                            { id -> editTransactionObserver.launch(id) },
                            null
                        ).apply {
                            addLoadStateListener { loadState ->
                                _binding?.noTransactions?.visibility =
                                    if ((loadState.source.refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached && this.itemCount < 1)) View.VISIBLE else View.GONE
                            }
                        }
                        binding.listTransactions.adapter = adapter
                    } else {
                        adapter?.setDataSourceFactory(database.transactionDao.getTransactions(query))
                    }
                    viewLifecycleOwner.lifecycleScope.launch(job) {
                        adapter?.transactionsPager?.flow?.collectLatest { pagingData ->
                            adapter?.submitData(pagingData)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
