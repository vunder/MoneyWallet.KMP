package ru.alexeystarchikov.moneywallet.Reports

import android.content.Context
import android.os.Bundle
import android.view.*
import android.widget.ProgressBar
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.Unbinder
import com.google.android.material.bottomnavigation.BottomNavigationView
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.OnBackPressed
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.Views.*
import javax.inject.Inject

class ReportViewFragment : Fragment(), OnBackPressed {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var viewModel: CustomReportViewModel? = null
    private var unbinder: Unbinder? = null

    @BindView(R.id.progressBar)
    lateinit var progressBar: ProgressBar

    @BindView(R.id.report_selection)
    lateinit var navigationBar: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
        val reportsViewModel: ReportsViewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(presenter.ReportType)
            viewModel!!.setPresenter(presenter, activity)
        }
        if (viewModel == null) {
            requireActivity().onBackPressed()
        }
        viewModel!!.selectedChartItem().observe(this, Observer {
            if (activity != null) {
                val fragmentManager = requireActivity().supportFragmentManager
                fragmentManager
                        .beginTransaction()
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                        .replace(R.id.report_view_container, ReportViewTransactionsFragment(), "reportView")
                        .addToBackStack("transactions")
                        .commit()
                navigationBar.visibility = View.GONE
                setHasOptionsMenu(false)
            }
        })
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        setHasOptionsMenu(true)
        val view = inflater.inflate(R.layout.fragment_report_view, container, false)
        unbinder = ButterKnife.bind(this, view)
        if (viewModel == null) {
            return view
        }
        refreshNavigationBar()
        val menu = navigationBar.menu
        menu.findItem(R.id.report_view_line).isVisible = viewModel!!.hasLineView()
        menu.findItem(R.id.report_view_bar).isVisible = viewModel!!.hasBarView()
        menu.findItem(R.id.report_view_pie).isVisible = viewModel!!.hasPieView()
        menu.findItem(R.id.report_view_list).isVisible = viewModel!!.hasListView()
        val prefs = requireContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        val id = prefs.getInt("id", 0)
        for (i in 0 until menu.size()) {
            val menuItem = menu.getItem(i)
            if (menuItem.isVisible && (menuItem.itemId == id || id == 0)) {
                menuItem.isChecked = true
                changeCurrentView(menuItem.itemId, true)
                break
            }
        }
        viewModel!!.refreshIfChanged()
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel!!.reportTitle().observe(viewLifecycleOwner, Observer { title: String? ->
            if (activity != null) {
                val actionBar = (activity as ReportsActivity?)!!.supportActionBar
                if (actionBar != null) {
                    actionBar.title = title
                }
            }
        })
        viewModel!!.progress().observe(viewLifecycleOwner, Observer { progress: Int? ->
            if (progress != null && progress > 0) {
                progressBar.visibility = View.VISIBLE
                progressBar.progress = progress
            } else {
                progressBar.visibility = View.INVISIBLE
            }
        })
    }

    override fun onDestroy() {
        if (unbinder != null) {
            unbinder!!.unbind()
        }
        viewModel!!.selectedChartItem().removeObservers(this)
        super.onDestroy()
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_report, menu)
    }

    private fun refreshNavigationBar() {
        val hasNavigation = (viewModel!!.hasLineView() || viewModel!!.hasBarView()
                || viewModel!!.hasPieView() || viewModel!!.hasListView())
        if (hasNavigation) {
            navigationBar.setOnNavigationItemSelectedListener { menuItem: MenuItem ->
                changeCurrentView(menuItem.itemId)
                true
            }
            navigationBar.visibility = View.VISIBLE
        } else {
            navigationBar.setOnNavigationItemSelectedListener(null)
            navigationBar.visibility = View.GONE
        }
    }

    private fun changeCurrentView(id: Int, override: Boolean = false) {
        if (!override && isCurrentView(id)) {
            return
        }
        if (context != null) {
            val prefs = requireContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
            prefs.edit().putInt("id", id).apply()
        }
        var fragment: Fragment? = null
        val prefix = viewModel!!.javaClass.name.replace("ReportViewModel", "").replace(".ViewModels.", ".Views.")
        when (id) {
            R.id.report_view_line -> fragment = try {
                val klass = Class.forName(prefix + ReportViewLineFragment::class.java.simpleName).asSubclass(Fragment::class.java)
                klass.newInstance()
            } catch (e: Exception) {
                ReportViewLineFragment()
            }
            R.id.report_view_bar -> fragment = try {
                val klass = Class.forName(prefix + ReportViewBarFragment::class.java.simpleName).asSubclass(Fragment::class.java)
                klass.newInstance()
            } catch (e: Exception) {
                ReportViewBarFragment()
            }
            R.id.report_view_pie -> fragment = try {
                val klass = Class.forName(prefix + ReportViewPieFragment::class.java.simpleName).asSubclass(Fragment::class.java)
                klass.newInstance()
            } catch (e: Exception) {
                ReportViewPieFragment()
            }
            R.id.report_view_list -> fragment = try {
                val klass = Class.forName(prefix + ReportViewListFragment::class.java.simpleName).asSubclass(Fragment::class.java)
                klass.newInstance()
            } catch (e: Exception) {
                ReportViewListFragment()
            }
        }
        if (fragment != null && activity != null) {
            val fragmentManager = requireActivity().supportFragmentManager
            val currentFragment = fragmentManager.findFragmentByTag("reportView")
            if (currentFragment is ReportViewTransactionsFragment) {
                fragmentManager.popBackStack()
            }
            fragmentManager
                    .beginTransaction()
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                    .replace(R.id.report_view_container, fragment, "reportView")
                    .commit()
        }
    }

    private fun isCurrentView(id: Int): Boolean {
        if (activity != null) {
            val fragmentManager = requireActivity().supportFragmentManager
            val fragment = fragmentManager.findFragmentByTag("reportView")
            return id == R.id.report_view_list && fragment is ReportViewListFragment ||
                    id == R.id.report_view_line && fragment is ReportLineView ||
                    id == R.id.report_view_bar && fragment is ReportBarView ||
                    id == R.id.report_view_pie && fragment is ReportViewPieFragment
        }
        return true
    }

    override fun onBackPressed(): Boolean {
        activity?.let {
            val fragmentManager = it.supportFragmentManager
            if (fragmentManager.backStackEntryCount < 2) {
                // When going back from non-transactions view, we need to remove report-view fragment.
                // Otherwise initial report-view set will not work since fragment would exists and
                // IsCurrentView would always return true
                val fragment = fragmentManager.findFragmentByTag("reportView")
                if (fragment != null) {
                    fragmentManager.beginTransaction().remove(fragment).commit()
                }
            } else {
                setHasOptionsMenu(true)
                refreshNavigationBar()
            }
        }
        context?.let {
            val prefs = it.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
        }
        return true
    }

    companion object {
        private const val PrefsName = "ReportPrefs"
        fun newInstance(): ReportViewFragment {
            val fragment = ReportViewFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}