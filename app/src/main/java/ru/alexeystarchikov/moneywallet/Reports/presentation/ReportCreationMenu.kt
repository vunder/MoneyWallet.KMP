package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel

@Composable
fun ReportCreationMenu(
    viewModel: CustomReportViewModel,
    onNewReportClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val configurationChanged by viewModel.configurationChange.collectAsStateWithLifecycle()
    val localContext = LocalContext.current

    IconButton(onClick = { menuExpanded = true }) {
        Icon(Icons.Default.MoreVert, contentDescription = null)
    }

    DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
        properties = PopupProperties(dismissOnBackPress = true)
    ) {
        DropdownMenuItem(
            enabled = configurationChanged,
            text = {
                Text(
                    text = stringResource(R.string.report_settings_save_new_report),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            onClick = {
                menuExpanded = false
                onNewReportClick()
            }
        )
        DropdownMenuItem(
            enabled = configurationChanged,
            text = {
                Text(
                    text = stringResource(R.string.report_settings_replace_existing_report),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            onClick = {
                menuExpanded = false
                viewModel.saveCurrentConfiguration(localContext)
            }
        )
    }
}
