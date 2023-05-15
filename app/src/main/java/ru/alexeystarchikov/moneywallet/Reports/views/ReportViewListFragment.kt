package ru.alexeystarchikov.moneywallet.Reports.views

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ISecondaryValue
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewListBinding
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.*

class ReportViewListFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewListBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewListBinding.inflate(inflater, container, false)

        binding.listView.layoutManager = LinearLayoutManager(context)
        binding.listView.adapter = ReportListAdapter()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    val adapter = binding.listView.adapter as ReportListAdapter?
                    if (adapter != null) {
                        combine(
                            viewModel.chartItems(),
                            viewModel.reportCurrency()
                        ) { list, currency -> adapter.setItems(list, currency) }.collect()
                    }
                }
                launch {
                    viewModel.totalValueText().collect {
                        binding.totalValueTitle.visibility = View.VISIBLE
                        binding.totalValue.visibility = View.VISIBLE
                        binding.totalValue.text = it
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private inner class ReportLineHolder(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        private val currency: Currency
    ) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_line, parent, false)),
        View.OnClickListener {
        private val mTitle: TextView = itemView.findViewById(R.id.report_line_title)
        private val mValue: TextView = itemView.findViewById(R.id.report_line_value)
        private val mSecondaryValue: TextView = itemView.findViewById(R.id.report_line_value_second)
        private var mChartItem: ChartItem? = null

        fun bind(item: ChartItem) {
            mChartItem = item
            mTitle.text = item.Title
            if (item is ISecondaryValue) {
                val value = (item as ISecondaryValue).secondaryValue
                if (item.Value.compareTo(value) == 0) {
                    mSecondaryValue.visibility = View.GONE
                } else {
                    mSecondaryValue.visibility = View.VISIBLE
                    mSecondaryValue.text = currency.amountToText(value)
                }
            } else {
                mSecondaryValue.visibility = View.GONE
            }
            mValue.text = currency.amountToText(item.Value)
        }

        override fun onClick(v: View) {
            viewModel.setChartItem(mChartItem!!)
        }

        init {
            val color = mValue.currentTextColor
            val r = Color.red(color)
            val g = Color.green(color)
            val b = Color.blue(color)
            val a = Color.alpha(color)
            mValue.setTextColor(Color.argb((a * 0.8).toInt(), r, g, b))
            itemView.setOnClickListener(this)
        }
    }

    private inner class ReportListAdapter : RecyclerView.Adapter<ReportLineHolder>() {
        private var mItems: List<ChartItem> = ArrayList()
        private lateinit var mCurrency: Currency

        override fun getItemCount(): Int {
            return mItems.size
        }

        override fun onBindViewHolder(reportLineHolder: ReportLineHolder, position: Int) {
            reportLineHolder.bind(mItems[position])
        }

        override fun onCreateViewHolder(viewGroup: ViewGroup, position: Int): ReportLineHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ReportLineHolder(layoutInflater, viewGroup, mCurrency)
        }

        fun setItems(items: List<ChartItem>, currency: Currency) {
            if (::mCurrency.isInitialized && mCurrency.id != currency.id)
                mItems = emptyList()
            mCurrency = currency
            val diffResult = DiffUtil.calculateDiff(ChartItemDiffCallback(mItems, items))
            mItems = items.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        private inner class ChartItemDiffCallback(
            private val oldItems: List<ChartItem>,
            private val newItems: List<ChartItem>
        ) : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size

            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return oldItems[oldItemPosition].Id == newItems[newItemPosition].Id
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return oldItems[oldItemPosition].Title == newItems[newItemPosition].Title &&
                        oldItems[oldItemPosition].Value.compareTo(newItems[newItemPosition].Value) == 0
            }
        }
    }
}
