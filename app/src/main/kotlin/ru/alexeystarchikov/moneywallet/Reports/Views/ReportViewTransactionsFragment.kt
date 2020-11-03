package ru.alexeystarchikov.moneywallet.Reports.Views

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.paging.PagedList
import androidx.recyclerview.widget.LinearLayoutManager
import ru.alexeystarchikov.moneywallet.RecyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportItemTransaction
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewTransactionsBinding
import ru.alexeystarchikov.moneywallet.models.Transaction

class ReportViewTransactionsFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewTransactionsBinding? = null
    private val binding get() = _binding!!
    private var adapter: TransactionAdapter? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentReportViewTransactionsBinding.inflate(inflater, container, false)

        binding.listTransactions.layoutManager = LinearLayoutManager(context)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.selectedChartItem().observe(viewLifecycleOwner, { chartItem: ChartItem ->
            val query = (viewModel as ReportItemTransaction).createTransactionsQuery(chartItem)
            binding.listTransactions.visibility = View.VISIBLE
            if (adapter != null) {
                adapter!!.mTransactionsList.removeObservers(viewLifecycleOwner)
            }
            adapter = TransactionAdapter(
                    activity,
                    database,
                    database.transactionDao.getTransactions(query),
                    { id: Long ->
                        val transactionIntent = newIntent(context, id.toInt())
                        startActivity(transactionIntent)
                    },
                    null
            )
            adapter!!.mTransactionsList.observe(viewLifecycleOwner, { pagedList: PagedList<Transaction?> ->
                adapter!!.submitList(pagedList)
                binding.noTransactions.visibility = if (pagedList.isEmpty()) View.VISIBLE else View.GONE
            })
            binding.listTransactions.adapter = adapter
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
