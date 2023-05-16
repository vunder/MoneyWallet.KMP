package ru.alexeystarchikov.moneywallet.Reports

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportListReportsSimpleBinding
import javax.inject.Inject

@AndroidEntryPoint
class ReportsSimpleListFragment : FragmentBase() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var _binding: FragmentReportListReportsSimpleBinding? = null
    private val binding get() = _binding!!
    private var viewModel: ReportsViewModel? = null
    private var reportList: List<ReportPresenter>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel =
            ViewModelProvider(requireActivity(), mViewModelFactory)[ReportsViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportListReportsSimpleBinding.inflate(inflater, container, false)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    viewModel?.reports?.filterNotNull()?.collect {
                        reportList = it.sortedBy { x -> x.ConfigName.isNullOrBlank() }
                        binding.reportSpinner.adapter =
                            ReportAdapter(requireContext(), reportList!!)
                        binding.reportSpinner.onItemSelectedListener =
                            object : AdapterView.OnItemSelectedListener {
                                var check = 0

                                override fun onItemSelected(
                                    parent: AdapterView<*>?,
                                    view: View?,
                                    position: Int,
                                    id: Long
                                ) {
                                    if (check++ > 0) {
                                        val item =
                                            binding.reportSpinner.adapter.getItem(position) as ReportPresenter
                                        viewModel?.selectReport(item)
                                    }
                                }

                                override fun onNothingSelected(parent: AdapterView<*>?) {
                                    TODO("Not yet implemented")
                                }
                            }
                    }
                }
                launch {
                    viewModel?.selectedReport?.collect {
                        val index = reportList?.indexOf(it) ?: -1
                        if (index >= 0)
                            binding.reportSpinner.setSelection(index)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class ReportAdapter(
        context: Context, list: List<ReportPresenter>
    ) : ArrayAdapter<ReportPresenter>(
        context,
        R.layout.list_item_report_simple,
        R.id.report_name,
        list
    ) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
            getRowView(position, convertView, parent, false)

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
            getRowView(position, convertView, parent, true)

        private fun getRowView(
            position: Int,
            convertView: View?,
            parent: ViewGroup,
            fullName: Boolean
        ): View {
            val holder: Holder
            var rowView = convertView
            if (rowView == null) {
                rowView = LayoutInflater.from(parent.context)
                    .inflate(R.layout.list_item_report_simple, parent, false)
                holder = Holder()
                holder.nameTextView = rowView.findViewById(R.id.report_name)
                holder.descriptionTextView = rowView.findViewById(R.id.report_description)
                rowView.tag = holder
            } else {
                holder = rowView.tag as Holder
            }
            val presenter: ReportPresenter? = getItem(position)
            if (presenter != null) {
                holder.nameTextView.text = presenter.Name
                holder.descriptionTextView.text = if (fullName) presenter.Description else null
            }
            return rowView!!
        }

        private class Holder {
            lateinit var nameTextView: TextView
            lateinit var descriptionTextView: TextView
        }
    }

    companion object {
        fun newInstance(): ReportsSimpleListFragment =
            ReportsSimpleListFragment().apply {
                arguments = Bundle()
            }
    }
}
