package ru.alexeystarchikov.moneywallet.Reports

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import javax.inject.Inject

@AndroidEntryPoint
class ReportsActivity : FragmentActivityBase() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var recreate = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        recreate = savedInstanceState != null
        setTitle(R.string.title_activity_reports)
        setContentView(R.layout.activity_reports)

        val viewModel: ReportsViewModel =
            ViewModelProvider(this, mViewModelFactory)[ReportsViewModel::class.java]
        viewModel.initialize(this)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.selectedReport.collect { presenter ->
                    val vm: CustomReportViewModel =
                        ViewModelProvider(
                            this@ReportsActivity,
                            mViewModelFactory
                        )[presenter.ReportType]
                    vm.setPresenter(
                        presenter,
                        this@ReportsActivity,
                        !recreate,
                        resetSelected = true
                    )
                    if (!recreate) {
                        if (findViewById<View?>(R.id.fragment_container) != null) {
                            lifecycleScope.launch {
                                repeatOnLifecycle(Lifecycle.State.RESUMED) {
                                    vm.reportTitle().collect { title = it }
                                }
                            }
                            for (i in 1..supportFragmentManager.fragments.count { it.javaClass != ReportsListFragment::class.java })
                                supportFragmentManager.popBackStackImmediate()
                            supportFragmentManager
                                .beginTransaction()
                                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                                .replace(
                                    R.id.fragment_container,
                                    ReportViewFragment.newInstance(presenter)
                                )
                                .addToBackStack(presenter.ReportType.simpleName + "." + presenter.ConfigName)
                                .commit()
                        } else {
                            supportFragmentManager
                                .beginTransaction()
                                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                                .replace(
                                    R.id.report_title_layout,
                                    ReportsSimpleListFragment.newInstance()
                                )
                                .replace(
                                    R.id.report_settings_layout,
                                    ReportSettingsFragment.newInstance(presenter)
                                )
                                .replace(
                                    R.id.report_chart_layout,
                                    ReportViewFragment.newInstance(presenter)
                                )
                                .commit()
                        }
                    }
                    recreate = false
                }
            }
        }
        supportFragmentManager.addOnBackStackChangedListener {
            val fragments = supportFragmentManager.fragments
            if (fragments.isNotEmpty() && fragments.last().javaClass == ReportsListFragment::class.java) {
                //Restoring title after custom report
                setTitle(R.string.title_activity_reports)
            }
        }
        if (supportFragmentManager.fragments.isEmpty()) {
            if (findViewById<View?>(R.id.fragment_container) != null) {
                supportFragmentManager
                    .beginTransaction()
                    .replace(R.id.fragment_container, ReportsListFragment.newInstance())
                    .commit()
            } else {
                lifecycleScope.launch {
                    viewModel.reports.filterNotNull().collect { viewModel.selectReport(it.first()) }
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.menu_report_settings) {
            lifecycleScope.launch {
                val viewModel =
                    ViewModelProvider(
                        this@ReportsActivity,
                        mViewModelFactory
                    )[ReportsViewModel::class.java]
                supportFragmentManager
                    .beginTransaction()
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                    .replace(
                        R.id.fragment_container,
                        ReportSettingsFragment.newInstance(viewModel.selectedReport.first())
                    )
                    .addToBackStack("reportSettings")
                    .commit()
            }
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
