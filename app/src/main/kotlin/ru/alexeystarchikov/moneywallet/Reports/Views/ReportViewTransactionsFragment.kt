package ru.alexeystarchikov.moneywallet.Reports.Views

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.lifecycle.Observer
import androidx.paging.PagedList
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.Unbinder
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener
import ru.alexeystarchikov.moneywallet.RecyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportItemTransaction
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewTransactionsBinding
import ru.alexeystarchikov.moneywallet.models.Transaction

class ReportViewTransactionsFragment : ReportViewFragmentBase() {
    private var unbinder: Unbinder? = null
    private var adapter: TransactionAdapter? = null

    @BindView(R.id.list_transactions)
    lateinit var transactionsView: RecyclerView

    @BindView(R.id.no_transactions)
    lateinit var noTransactionsTextView: TextView

    lateinit var binding: FragmentReportViewTransactionsBinding

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = FragmentReportViewTransactionsBinding.inflate(inflater, container, false)

        unbinder = ButterKnife.bind(this, binding.root)
        transactionsView.layoutManager = LinearLayoutManager(context)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.selectedChartItem().observe(viewLifecycleOwner, Observer { chartItem: ChartItem? ->
            val query = (viewModel as ReportItemTransaction).createTransactionsQuery(chartItem)
            if (query != null) {
                transactionsView.visibility = View.VISIBLE
                if (adapter != null) {
                    adapter!!.mTransactionsList.removeObservers(viewLifecycleOwner)
                }
                adapter = TransactionAdapter(
                        activity,
                        database,
                        database.transactionDao.getTransactions(query),
                        OnIdClickListener { id: Long ->
                            val transactionIntent = newIntent(context, id.toInt())
                            startActivity(transactionIntent)
                        },
                        null
                )
                adapter!!.mTransactionsList.observe(viewLifecycleOwner, Observer { pagedList: PagedList<Transaction?> ->
                    adapter!!.submitList(pagedList)
                    noTransactionsTextView.visibility = if (pagedList.isEmpty()) View.VISIBLE else View.GONE
                })
                transactionsView.adapter = adapter
            }
        })
    }

    override fun onDestroyView() {
        unbinder!!.unbind()
        super.onDestroyView()
    }
}