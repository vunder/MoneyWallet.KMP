package ru.alexeystarchikov.moneywallet.Reports

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.core.os.bundleOf
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter.Companion.deserialize
import ru.alexeystarchikov.moneywallet.Reports.views.ReportBarView
import ru.alexeystarchikov.moneywallet.Reports.views.ReportLineView
import ru.alexeystarchikov.moneywallet.Reports.views.ReportViewBarFragment
import ru.alexeystarchikov.moneywallet.Reports.views.ReportViewLineFragment
import ru.alexeystarchikov.moneywallet.Reports.views.ReportViewListFragment
import ru.alexeystarchikov.moneywallet.Reports.views.ReportViewPieFragment
import ru.alexeystarchikov.moneywallet.Reports.views.ReportViewTransactionsFragment
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewBinding
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import javax.inject.Inject

@AndroidEntryPoint
class ReportViewFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var viewModel: CustomReportViewModel? = null
    private var _binding: FragmentReportViewBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val presenter = arguments?.deserialize()
        if (presenter != null) {
            viewModel =
                ViewModelProvider(requireActivity(), viewModelFactory)[presenter.reportType]
            viewModel!!.setPresenter(presenter, requireActivity())
        }
        if (viewModel == null) {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        requireActivity().onBackPressedDispatcher.addCallback(this) {
            this.isEnabled = false
            backPressed()
            activity?.onBackPressedDispatcher?.onBackPressed()
            this.isEnabled = true
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewBinding.inflate(inflater, container, false)
        if (viewModel == null) {
            return binding.root
        }
        refreshNavigationBar()
        val menu = binding.reportSelection.menu
        menu.findItem(R.id.report_view_line).isVisible = viewModel!!.hasLineView()
        menu.findItem(R.id.report_view_bar).isVisible = viewModel!!.hasBarView()
        menu.findItem(R.id.report_view_pie).isVisible = viewModel!!.hasPieView()
        menu.findItem(R.id.report_view_list).isVisible = viewModel!!.hasListView()
        val prefs = requireContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        val id = prefs.getInt("id", 0)
        var hasChecked = false
        for (i in 0 until menu.size()) {
            val menuItem = menu.getItem(i)
            if (menuItem.isVisible && (menuItem.itemId == id || id == 0)) {
                menuItem.isChecked = true
                changeCurrentView(menuItem.itemId, true)
                hasChecked = true
                break
            }
        }
        if (!hasChecked) {
            (0 until menu.size())
                .map { menu.getItem(it) }
                .firstOrNull { it.isVisible }
                ?.let { menuItem ->
                    menuItem.isChecked = true
                    changeCurrentView(menuItem.itemId, true)
                }
        }
        viewModel?.refreshIfChanged()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (activity?.findViewById<View?>(R.id.fragment_container) != null) {
            requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    viewModel?.selectedChartItem()
                        ?.filter { it.Id.isNotEmpty() }
                        ?.collect {
                            requireActivity().supportFragmentManager.commit {
                                setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                                replace(
                                    R.id.report_view_container,
                                    ReportViewTransactionsFragment().apply { arguments = bundleOf("presenter" to viewModel!!.presenter!!) },
                                    "reportView"
                                )
                                addToBackStack("transactions")
                            }
                            binding.reportSelection.visibility = View.GONE
                            requireActivity().removeMenuProvider(this@ReportViewFragment)
                        }
                }
                launch {
                    viewModel!!.progress().collect { progress ->
                        if (progress != null) {
                            binding.progressBar.visibility = View.VISIBLE
                            binding.progressBar.progress = progress
                        } else {
                            binding.progressBar.visibility = View.INVISIBLE
                        }
                    }
                }
            }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_report, menu)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun refreshNavigationBar() {
        if (viewModel == null || _binding == null)
            return

        val hasNavigation = viewModel!!.hasLineView() || viewModel!!.hasBarView()
                || viewModel!!.hasPieView() || viewModel!!.hasListView()
        if (hasNavigation) {
            binding.reportSelection.setOnItemSelectedListener { menuItem: MenuItem ->
                changeCurrentView(menuItem.itemId)
                true
            }
            binding.reportSelection.visibility = View.VISIBLE
        } else {
            binding.reportSelection.setOnItemSelectedListener(null)
            binding.reportSelection.visibility = View.GONE
        }
    }

    private fun changeCurrentView(id: Int, override: Boolean = false) {
        if (!override && isCurrentView(id))
            return
        val prefs = requireContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        prefs.edit().putInt("id", id).apply()
        val prefix = viewModel!!.javaClass.name
            .replace("ReportViewModel", "")
            .replace(".ViewModels.", ".views.")
            val args = viewModel!!.presenter!!.serialize()
        when (id) {
            R.id.report_view_line -> try {
                val klass = Class.forName(prefix + ReportViewLineFragment::class.java.simpleName)
                    .asSubclass(Fragment::class.java)
                klass.newInstance().apply { arguments = args }
            } catch (e: Exception) {
                ReportViewLineFragment().apply { arguments = args }
            }

            R.id.report_view_bar -> try {
                val klass = Class.forName(prefix + ReportViewBarFragment::class.java.simpleName)
                    .asSubclass(Fragment::class.java)
                klass.newInstance().apply { arguments = args }
            } catch (e: Exception) {
                ReportViewBarFragment().apply { arguments = args }
            }

            R.id.report_view_pie -> try {
                val klass = Class.forName(prefix + ReportViewPieFragment::class.java.simpleName)
                    .asSubclass(Fragment::class.java)
                klass.newInstance().apply { arguments = args }
            } catch (e: Exception) {
                ReportViewPieFragment().apply { arguments = args }
            }

            R.id.report_view_list -> try {
                val klass = Class.forName(prefix + ReportViewListFragment::class.java.simpleName)
                    .asSubclass(Fragment::class.java)
                klass.newInstance().apply { arguments = args }
            } catch (e: Exception) {
                ReportViewListFragment().apply { arguments = args }
            }

            else -> null
        }?.let {
            requireActivity().supportFragmentManager.apply {
                if (findFragmentByTag("reportView") is ReportViewTransactionsFragment)
                    popBackStack()
                commit {
                    setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                    replace(R.id.report_view_container, it, "reportView")
                }
            }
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

    private fun backPressed() {
        val fragmentManager = activity?.supportFragmentManager ?: return
        if (fragmentManager.backStackEntryCount < 2) {
            // When going back from non-transactions view, we need to remove report-view fragment.
            // Otherwise initial report-view set will not work since fragment would exists and
            // IsCurrentView would always return true
            fragmentManager.findFragmentByTag("reportView")?.let {
                fragmentManager.commit(true) { remove(it) }
            }
            viewModel?.cancelReport()
        } else {
            if (this.view != null)
                requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
            refreshNavigationBar()
        }
        val prefs = requireContext().getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PrefsName = "ReportPrefs"

        fun newInstance(presenter: ReportPresenter): ReportViewFragment =
            ReportViewFragment().apply {
                arguments = presenter.serialize()
            }
    }
}
