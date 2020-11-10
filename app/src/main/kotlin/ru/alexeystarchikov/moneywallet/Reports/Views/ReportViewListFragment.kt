package ru.alexeystarchikov.moneywallet.Reports.Views

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ISecondaryValue
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewListBinding
import java.util.*

class ReportViewListFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewListBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentReportViewListBinding.inflate(inflater, container, false)

        binding.listView.layoutManager = LinearLayoutManager(context)
        binding.listView.adapter = ReportListAdapter()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = binding.listView.adapter as ReportListAdapter?
        if (adapter != null) {
            viewModel.chartItems().observe(viewLifecycleOwner, { items: List<ChartItem> -> adapter.setItems(items) })
        }
        viewModel.totalValueText().observe(viewLifecycleOwner, { value: String? ->
            binding.totalValueTitle.visibility = View.VISIBLE
            binding.totalValue.visibility = View.VISIBLE
            binding.totalValue.text = value
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private inner class ReportLineHolder(inflater: LayoutInflater, parent: ViewGroup?) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_line, parent, false)), View.OnClickListener {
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
                    mSecondaryValue.text = viewModel.reportCurrency().amountToText(value)
                }
            } else {
                mSecondaryValue.visibility = View.GONE
            }
            mValue.text = viewModel.reportCurrency().amountToText(item.Value)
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
        override fun getItemCount(): Int {
            return mItems.size
        }

        override fun onBindViewHolder(reportLineHolder: ReportLineHolder, position: Int) {
            reportLineHolder.bind(mItems[position])
        }

        override fun onCreateViewHolder(viewGroup: ViewGroup, position: Int): ReportLineHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ReportLineHolder(layoutInflater, viewGroup)
        }

        fun setItems(items: List<ChartItem>) {
            val diffResult = DiffUtil.calculateDiff(ChartItemDiffCallback(items, mItems))
            mItems = items
            diffResult.dispatchUpdatesTo(this)
        }

        private inner class ChartItemDiffCallback(var mNewItems: List<ChartItem>?, var mOldItems: List<ChartItem>?) : DiffUtil.Callback() {
            override fun getOldListSize(): Int {
                return if (mOldItems != null) mOldItems!!.size else 0
            }

            override fun getNewListSize(): Int {
                return if (mNewItems != null) mNewItems!!.size else 0
            }

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return mOldItems!![oldItemPosition].Id == mNewItems!![newItemPosition].Id
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return mOldItems!![oldItemPosition].Title == mNewItems!![newItemPosition].Title &&
                        mOldItems!![oldItemPosition].Value.compareTo(mNewItems!![newItemPosition].Value) == 0
            }
        }
    }
}
