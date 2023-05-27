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
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.calendar.CalendarViewFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewTransactionsBinding

class ReportViewTransactionsFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewTransactionsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: TransactionAdapter
    private val editTransactionObserver =
        registerForActivityResult(CalendarViewFragment.TransactionEditActivityContract()) { changed ->
            if (changed)
                viewModel.forceRefresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        adapter = TransactionAdapter(
            requireContext(),
            database,
            { id -> editTransactionObserver.launch(id) },
            null
        ).apply {
            addLoadStateListener { loadState ->
                _binding?.noTransactions?.visibility =
                    if ((loadState.source.refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached && this.itemCount < 1)) View.VISIBLE else View.GONE
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewTransactionsBinding.inflate(inflater, container, false)

        binding.listTransactions.layoutManager = LinearLayoutManager(context)
        binding.listTransactions.adapter = adapter
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.getTransactions().collect {
                    adapter.submitData(it)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
