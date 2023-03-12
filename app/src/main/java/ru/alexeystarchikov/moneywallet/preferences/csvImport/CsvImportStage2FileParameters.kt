package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportFileParametersBinding
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow

class CsvImportStage2FileParameters : FragmentBase() {
    private val mViewModel: CsvImportViewModel by activityViewModels()

    private var _binding: FragmentCsvImportFileParametersBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCsvImportFileParametersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.clearDatabase.collect {
                    binding.clearDatabase.isChecked = it
                }
            }
        }
        binding.clearDatabase.setOnCheckedChangeListener { _, isChecked -> mViewModel.setClearDatabase(isChecked) }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.skipFirstRow.collect {
                    binding.skipFirstRow.isChecked = it
                }
            }
        }
        binding.skipFirstRow.setOnCheckedChangeListener { _, isChecked -> mViewModel.setSkipFirstRow(isChecked) }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.separator.collect {
                    binding.separator.editText?.setText(it)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.separator.editText?.textChangesFlow()?.collect {
                    mViewModel.setSeparator(it)
                    binding.separator.error = if (it.isBlank())
                        getString(R.string.prefs_database_import_from_csv_parameters_data_separator_empty_error)
                    else
                        null
                }
            }
        }
    }
}
