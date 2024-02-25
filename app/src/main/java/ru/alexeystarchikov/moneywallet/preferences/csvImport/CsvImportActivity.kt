package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import javax.inject.Inject

@AndroidEntryPoint
class CsvImportActivity : SingleFragmentActivity() {
    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    override fun createFragment(): Fragment =
        CsvImportFragment()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.prefs_database_import_from_csv_title)

        if (!preferenceAccessor.isProVersion) {
            AlertDialog.Builder(this)
                .setTitle(R.string.prefs_purchase_unlock_title)
                .setMessage(R.string.prefs_database_import_from_csv_not_available_in_free_version)
                .setPositiveButton(R.string.dialog_ok) { _, _ ->
                    onBackPressedDispatcher.onBackPressed()
                }
                .show()
        }
    }
}
