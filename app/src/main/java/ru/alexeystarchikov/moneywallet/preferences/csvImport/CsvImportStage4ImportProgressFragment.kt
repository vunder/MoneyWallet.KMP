package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportProgressBinding
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.ImportProgressStatus

class CsvImportStage4ImportProgressFragment : FragmentBase() {
    private val mViewModel: CsvImportViewModel by activityViewModels()

    private var _binding: FragmentCsvImportProgressBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCsvImportProgressBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.importStatus.collect {
                    binding.status.setText(
                        when (it) {
                            ImportProgressStatus.None ->
                                R.string.prefs_database_import_from_csv_title
                            ImportProgressStatus.ImportingAccounts ->
                                R.string.prefs_database_import_from_csv_progress_importing_accounts
                            ImportProgressStatus.ImportingTransactions ->
                                R.string.prefs_database_import_from_csv_progress_importing_transactions
                            ImportProgressStatus.ImportingTransfers ->
                                R.string.prefs_database_import_from_csv_progress_importing_transfers
                        }
                    )
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Main) {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.importProgress.collect {
                    binding.progress.text = "$it%"
                }
            }
        }
    }
}
