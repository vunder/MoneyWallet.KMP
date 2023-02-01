package ru.alexeystarchikov.moneywallet.preferences.CsvImport

import android.os.Bundle
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.FragmentBase

@AndroidEntryPoint
class CsvImportFragment : FragmentBase() {
    private val mViewModel by activityViewModels<CsvImportViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mViewModel.init()
    }
}
