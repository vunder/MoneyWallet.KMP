package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportWelcomeBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import java.io.FileNotFoundException

@AndroidEntryPoint
class CsvImportStage1WelcomeFragment : FragmentBase() {
    private val mViewModel by activityViewModels<CsvImportViewModel>()

    private var _binding: FragmentCsvImportWelcomeBinding? = null
    private val binding get() = _binding!!

    private var importContentObserver: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.GetContent()) {
            if (it != null)
                importCsvDataFromUri(it)
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCsvImportWelcomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.selectCsvFile.setOnClickListener {
            importContentObserver.launch("text/*")//*/* }
        }
    }

    override fun onDestroy() {
        importContentObserver.unregister()
        super.onDestroy()
    }

    private fun importCsvDataFromUri(uri: Uri) {
        try {
            requireActivity().contentResolver.openInputStream(uri).use { inputStream ->
                mViewModel.inputStream = inputStream!!
            }
        } catch (e: Throwable) {
            if (e is FileNotFoundException)
                Toast.makeText(
                    requireContext(),
                    "Cannot open file from uri: $uri",
                    Toast.LENGTH_LONG
                ).show()
            else
                CrashesHelper.logError(e, "CsvImport.FileSelect")
        }
    }
}
