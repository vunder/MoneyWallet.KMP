package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_progress_importing_accounts
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_progress_importing_transactions
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_progress_importing_transfers
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_title
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.ImportProgressStatus

@Composable
fun ImportProgressStageScreen(
    viewModel: CsvImportViewModel,
    modifier: Modifier
) {
    val progress by viewModel.importProgress.collectAsState()
    val status by viewModel.importStatus.collectAsState()

    Column(modifier = modifier) {
        Text(
            text = "$progress%",
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = stringResource(
                when (status) {
                    ImportProgressStatus.None -> Res.string.prefs_database_import_from_csv_title
                    ImportProgressStatus.ImportingAccounts -> Res.string.prefs_database_import_from_csv_progress_importing_accounts
                    ImportProgressStatus.ImportingTransactions -> Res.string.prefs_database_import_from_csv_progress_importing_transactions
                    ImportProgressStatus.ImportingTransfers -> Res.string.prefs_database_import_from_csv_progress_importing_transfers
                }
            ),
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}
