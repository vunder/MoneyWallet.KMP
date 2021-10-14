package ru.alexeystarchikov.moneywallet.Reports

import android.os.Bundle
import android.view.KeyEvent
import android.view.MenuItem
import android.view.View
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.FragmentActivityBase
import ru.alexeystarchikov.moneywallet.OnBackPressed
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import javax.inject.Inject

class ReportsActivity : FragmentActivityBase() {
    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var recreate = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        recreate = savedInstanceState != null
        setTitle(R.string.title_activity_reports)
        setContentView(R.layout.activity_reports)
        (application as App).appComponent.inject(this)
        val viewModel: ReportsViewModel =
            ViewModelProvider(this, mViewModelFactory).get(ReportsViewModel::class.java)
        viewModel.selectedReport.observe(this, { presenter: ReportPresenter ->
            val vm: CustomReportViewModel =
                ViewModelProvider(this, mViewModelFactory).get(presenter.ReportType)
            vm.setPresenter(presenter, this, !recreate, resetSelected = true)
            if (!recreate) {
                if (findViewById<View?>(R.id.fragment_container) != null) {
                    vm.reportTitle().observe(this) { title = it }
                    for (i in 1..supportFragmentManager.fragments.count { it.javaClass != ReportsListFragment::class.java })
                        supportFragmentManager.popBackStackImmediate()
                    supportFragmentManager
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                        .replace(R.id.fragment_container, ReportViewFragment.newInstance())
                        .addToBackStack(presenter.ReportType.simpleName + "." + presenter.ConfigName)
                        .commit()
                } else {
                    supportFragmentManager
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                        .replace(R.id.report_title_layout, ReportsSimpleListFragment.newInstance())
                        .commit()
                    supportFragmentManager
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                        .replace(R.id.report_settings_layout, ReportSettingsFragment.newInstance())
                        .commit()
                    supportFragmentManager
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                        .replace(R.id.report_chart_layout, ReportViewFragment.newInstance())
                        .commit()
                }
            }
            recreate = false
        })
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
                viewModel.reports.observe(
                    this,
                    { reports -> viewModel.selectReport(reports.first()) })
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.menu_report_settings) {
            supportFragmentManager
                .beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                .replace(R.id.fragment_container, ReportSettingsFragment.newInstance())
                .addToBackStack("reportSettings")
                .commit()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private var backPressed: Boolean = false

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (!canGoBack()) {
                backPressed = true
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onBackPressed() {
        val fm = supportFragmentManager
        val fragment = fm.findFragmentById(R.id.fragment_container)
        if (!backPressed && fragment is OnBackPressed) {
            if (fragment.onBackPressed()) {
                super.onBackPressed()
            }
        } else {
            super.onBackPressed()
        }
    }

    private fun canGoBack(): Boolean {
        val fragment = supportFragmentManager.fragments.first()
        return if (fragment is OnBackPressed) {
            (fragment as OnBackPressed).onBackPressed()
        } else true
    }
}
