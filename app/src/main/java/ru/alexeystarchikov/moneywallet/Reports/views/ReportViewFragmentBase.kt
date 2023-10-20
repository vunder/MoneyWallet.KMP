package ru.alexeystarchikov.moneywallet.Reports.views

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

@AndroidEntryPoint
abstract class ReportViewFragmentBase : ComposableFragmentBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    protected lateinit var viewModel: CustomReportViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val presenter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            arguments?.getSerializable("presenter", ReportPresenter::class.java)
        else
            arguments?.getSerializable("presenter") as? ReportPresenter
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
            viewModel.setPresenter(presenter, requireActivity())
        }
        if (!::viewModel.isInitialized) {
            Toast.makeText(requireContext(), "Viewmodel was not created", Toast.LENGTH_SHORT).show()
            activity?.onBackPressedDispatcher?.onBackPressed()
        }
    }

    @Composable
    override fun ComposableContent() {
        TODO("Not yet implemented")
    }

    protected fun getTextColor(): Int =
        ContextCompat.getColor(requireContext(), R.color.primary_text)
//    protected fun getTextColor(): Int {
//        val currentNightMode = (resources.configuration.uiMode
//                and Configuration.UI_MODE_NIGHT_MASK)
//        return ContextCompat.getColor(
//            requireContext(),
//            if (currentNightMode == Configuration.UI_MODE_NIGHT_YES) android.R.color.primary_text_dark else android.R.color.primary_text_light
//        )
//        //        switch (currentNightMode) {
////            case Configuration.UI_MODE_NIGHT_NO:
////                // Night mode is not active, we're in day time
////            case Configuration.UI_MODE_NIGHT_YES:
////                // Night mode is active, we're at night!
////            case Configuration.UI_MODE_NIGHT_UNDEFINED:
////                // We don't know what mode we're in, assume notnight
////        }
//    }
}
