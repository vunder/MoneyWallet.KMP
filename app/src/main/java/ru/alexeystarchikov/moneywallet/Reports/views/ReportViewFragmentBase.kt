package ru.alexeystarchikov.moneywallet.Reports.views

import android.content.res.Configuration
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import javax.inject.Inject

open class ReportViewFragmentBase : FragmentBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var _viewModel: CustomReportViewModel? = null
    protected val viewModel get() = _viewModel!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        val reportsViewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
        if (presenter != null) {
            _viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
            _viewModel?.setPresenter(presenter, requireActivity())
        }
        if (_viewModel == null) {
            activity?.onBackPressed()
        }
    }

    fun getTextColor(): Int {
        val currentNightMode = (resources.configuration.uiMode
                and Configuration.UI_MODE_NIGHT_MASK)
        return ContextCompat.getColor(requireContext(), if (currentNightMode == Configuration.UI_MODE_NIGHT_YES) android.R.color.primary_text_dark else android.R.color.primary_text_light)
        //        switch (currentNightMode) {
//            case Configuration.UI_MODE_NIGHT_NO:
//                // Night mode is not active, we're in day time
//            case Configuration.UI_MODE_NIGHT_YES:
//                // Night mode is active, we're at night!
//            case Configuration.UI_MODE_NIGHT_UNDEFINED:
//                // We don't know what mode we're in, assume notnight
//        }
    }
}
