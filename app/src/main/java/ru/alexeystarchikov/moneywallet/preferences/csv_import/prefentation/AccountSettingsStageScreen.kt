package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.csvImport.CsvImportViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountSettingsStageScreen(
    viewModel: CsvImportViewModel,
    modifier: Modifier
) {
    val accounts by viewModel.accountsMapping.collectAsState()

    LazyColumn(modifier = modifier) {
        stickyHeader {
            Text(
                text = stringResource(id = R.string.prefs_database_import_from_csv_account_settings_message),
                fontSize = 18.sp
            )
        }
        items(items = accounts) {
            ImportAccountListItem(it)
        }
    }
}
