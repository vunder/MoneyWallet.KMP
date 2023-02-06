package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportFileParametersBinding

class CsvImportStage2FileParameters : FragmentBase() {
    private val mViewModel by activityViewModels<CsvImportViewModel>()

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
}
