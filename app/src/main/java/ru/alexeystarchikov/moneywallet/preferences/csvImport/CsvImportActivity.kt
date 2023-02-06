package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.os.Bundle
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

@AndroidEntryPoint
class CsvImportActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment =
        CsvImportFragment()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.prefs_database_import_from_csv_title)
    }
}
