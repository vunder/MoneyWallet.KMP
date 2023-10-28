package ru.alexeystarchikov.moneywallet.Reports

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.compose.runtime.Composable
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.dialogs.NewCustomReportDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter.Companion.deserialize
import ru.alexeystarchikov.moneywallet.Reports.presentation.ReportSettingsScreen
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

@AndroidEntryPoint
class ReportSettingsFragment : ComposableFragmentBase(), MenuProvider {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var viewModel: CustomReportViewModel? = null
    private var optionsMenu: Menu? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val presenter = arguments?.deserialize()
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.reportType]
        }
    }

    @Composable
    override fun ComposableContent() {
        ReportSettingsScreen(viewModel!!, database)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_report_settings, menu)
        optionsMenu = menu
        updateMenu()
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.save_new_report -> {
                lifecycleScope.launch {
                    val presenter = arguments?.deserialize()
                    NewCustomReportDialogFragment.createCustomReport(
                        presenter!!,
                        requireActivity().supportFragmentManager
                    )
                        .collect {
                            viewModel?.saveNewReport(requireActivity(), it)
                            ViewModelProvider(
                                requireActivity(),
                                viewModelFactory
                            )[ReportsViewModel::class.java].addCustomReport(
                                viewModel!!.presenter!!,
                                requireContext()
                            )
                            updateMenu()
                        }
                }
                return true
            }

            R.id.replace_existing_report -> {
                viewModel!!.saveCurrentConfiguration(requireContext())
                updateMenu()
                return true
            }
        }
        return false
    }

    private fun updateMenu() {
        optionsMenu?.findItem(R.id.save_new_report)?.isEnabled = viewModel!!.configuration.changed()
        optionsMenu?.findItem(R.id.replace_existing_report)?.isEnabled =
            viewModel!!.configuration.changed()
    }

    companion object {
        fun newInstance(presenter: ReportPresenter): ReportSettingsFragment =
            ReportSettingsFragment().apply {
                arguments = presenter.serialize()
            }
    }
}
