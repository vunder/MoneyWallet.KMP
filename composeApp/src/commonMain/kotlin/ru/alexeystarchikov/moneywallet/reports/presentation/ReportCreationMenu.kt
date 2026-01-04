package ru.alexeystarchikov.moneywallet.reports.presentation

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
import androidx.compose.ui.window.PopupProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_more_vert_24
import moneywallet.composeapp.generated.resources.report_settings_replace_existing_report
import moneywallet.composeapp.generated.resources.report_settings_save_new_report
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ReportCreationMenu(
    enabled: Boolean,
    onNewReportClick: () -> Unit,
    onSaveReportClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    IconButton(onClick = { menuExpanded = true }) {
        Icon(painterResource(Res.drawable.baseline_more_vert_24), contentDescription = null)
    }

    DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
        properties = PopupProperties(dismissOnBackPress = true)
    ) {
        DropdownMenuItem(
            enabled = enabled,
            text = {
                Text(
                    text = stringResource(Res.string.report_settings_save_new_report),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            onClick = {
                menuExpanded = false
                onNewReportClick()
            }
        )
        DropdownMenuItem(
            enabled = enabled,
            text = {
                Text(
                    text = stringResource(Res.string.report_settings_replace_existing_report),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            onClick = {
                menuExpanded = false
                onSaveReportClick()
            }
        )
    }
}
