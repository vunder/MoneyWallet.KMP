package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

@Composable
fun DatabasePreferencesContent(
    modifier: Modifier = Modifier,
    onNavigateToImport: () -> Unit,
    onPurchaseDialog: (String) -> Unit
) {
    val localContext = LocalContext.current
    val scrollState = rememberScrollState()
    var savedBackupsItemPosition by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        (localContext as? Activity)?.intent?.let {
            if (it.extras?.containsKey("scrollTo") == true) {
                val destination = it.extras?.getString("scrollTo", "")
                it.removeExtra("scrollTo")
                if (destination == "saved_backups") {
                    delay(200)
                    scrollState.animateScrollTo(savedBackupsItemPosition.toInt())
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        DatabaseBackupPreferencesContent()

        DatabaseRestorePreferencesContent()

        Spacer(modifier = Modifier.then(Modifier.onGloballyPositioned {
            savedBackupsItemPosition = it.positionInRoot().y
        }))
        DatabaseSavedBackupsPreferencesContent()

        DatabaseImportExportPreferencesContent(
            onNavigateToImport = onNavigateToImport,
            onCsvExportLimitations = { onPurchaseDialog("csv-export") },
            onExcelExportLimitations = { onPurchaseDialog("excel-export") }
        )

        DatabaseOtherPreferencesContent()
    }
}
