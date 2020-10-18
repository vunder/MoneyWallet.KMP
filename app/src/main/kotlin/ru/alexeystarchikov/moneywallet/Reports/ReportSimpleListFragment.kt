package ru.alexeystarchikov.moneywallet.Reports

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.brandongogetap.stickyheaders.StickyLayoutManager
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportListReportsBinding
import javax.inject.Inject

class ReportSimpleListFragment : Fragment() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private lateinit var binding: FragmentReportListReportsBinding
    private var viewModel: ReportsViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(requireActivity(), mViewModelFactory).get(ReportsViewModel::class.java)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = FragmentReportListReportsBinding.inflate(inflater, container, false)

        val adapter = ReportsListFragment.ReportAdapter(viewModel!!, requireActivity(), false)
        binding.reportsRecyclerView.layoutManager = StickyLayoutManager(context, adapter).apply {
            elevateHeaders(true)
        }
        binding.reportsRecyclerView.adapter = adapter

        return binding.root
    }

    companion object {
        fun newInstance(): ReportSettingsFragment =
            ReportSettingsFragment().apply {
                arguments = Bundle()
            }
    }
}
