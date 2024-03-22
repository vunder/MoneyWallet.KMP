package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.CsvImportConfigurationStep

@AndroidEntryPoint
class CsvImportFragment : FragmentBase() {
    private val mViewModel by activityViewModels<CsvImportViewModel>()

    private var _binding: FragmentCsvImportBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mViewModel.init()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCsvImportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.goBack.setOnClickListener {
            mViewModel.goBack()
        }
        binding.goForward.setOnClickListener {
            mViewModel.goForward()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.hasPrev.collect {
                    binding.goBack.visibility = if (it) View.VISIBLE else View.GONE
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.canDoPrev.collect {
                    binding.goBack.isEnabled = it
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.hasNext.collect {
                    binding.goForward.visibility = if (it) View.VISIBLE else View.GONE
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.canDoNext.collect {
                    binding.goForward.isEnabled = it
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.results.filterNotNull().collect {
                    if (it.anyChange())
                        PreferencesHelper.resetDashboard(requireContext())
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.prefs_database_import_from_csv_title)
                        .setMessage(
                            getString(
                                R.string.prefs_database_import_from_csv_completed,
                                it.duration.toString(),
                                it.accounts,
                                it.transactions,
                                it.splits,
                                it.transfers
                            )
                        )
                        .setOnDismissListener {
                            requireActivity().onBackPressedDispatcher.onBackPressed()
                        }
                        .setPositiveButton(R.string.dialog_ok, null)
                        .setCancelable(false)
                        .show()
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.errors.filter { it.isNotBlank() }.collect {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.prefs_database_import_from_csv_title)
                        .setMessage(getString(R.string.prefs_database_import_from_csv_error, it))
                        .setOnDismissListener {
                            requireActivity().onBackPressedDispatcher.onBackPressed()
                        }
                        .setPositiveButton(R.string.dialog_ok, null)
                        .setCancelable(false)
                        .show()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.stage.collect {
                    when (it) {
                        CsvImportConfigurationStep.WelcomeAndFileSelect ->
                            requireActivity().supportFragmentManager.beginTransaction()
                                .replace(R.id.wizard_placeholder, CsvImportStage1WelcomeFragment())
                                .commit()
                        CsvImportConfigurationStep.FileParameters ->
                            requireActivity().supportFragmentManager.beginTransaction()
                                .replace(
                                    R.id.wizard_placeholder,
                                    CsvImportStage2FileParametersFragment()
                                )
                                .commit()
                        CsvImportConfigurationStep.AccountSettings ->
                            requireActivity().supportFragmentManager.beginTransaction()
                                .replace(
                                    R.id.wizard_placeholder,
                                    CsvImportStage3AccountSettingsFragment()
                                )
                                .commit()
                        CsvImportConfigurationStep.ImportProgress ->
                            requireActivity().supportFragmentManager.beginTransaction()
                                .replace(
                                    R.id.wizard_placeholder,
                                    CsvImportStage4ImportProgressFragment()
                                )
                                .commit()
                        CsvImportConfigurationStep.Finish -> {
//                            PreferencesHelper.resetDashboard(requireContext())
//                            AlertDialog.Builder(requireContext().applicationContext)
//                                .setTitle(R.string.prefs_database_import_from_csv_title)
//                                .setMessage(R.string.prefs_database_import_from_csv_completed)
//                                .setPositiveButton(R.string.dialog_ok, null)
//                                .setOnDismissListener {
//                            requireActivity().onBackPressedDispatcher.onBackPressed()
//                                    requireActivity().finish()
//                                }
//                                .setCancelable(false)
//                                .show()
                        }
                    }
                }
            }
        }
    }
}
