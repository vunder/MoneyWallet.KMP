package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.report_settings_new_report_description
import moneywallet.composeapp.generated.resources.report_settings_new_report_name
import moneywallet.composeapp.generated.resources.report_settings_save_new_report
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.reports.models.TextUI
import kotlin.uuid.Uuid

@Composable
fun NewReportDialog(
    reportType: ReportClassType,
    sourceName: String,
    sourceDescription: String?,
    onDismissRequest: () -> Unit,
    onConfirm: (ReportPresenter) -> Unit
) {
    var reportName by remember(sourceName) { mutableStateOf(sourceName) }
    var reportDescription by remember(sourceDescription) { mutableStateOf(sourceDescription ?: "") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringResource(Res.string.report_settings_save_new_report)) },
        text = {
            Card {
                Column {
                    TextField(
                        label = { Text(text = stringResource(Res.string.report_settings_new_report_name)) },
                        value = reportName,
                        onValueChange = { reportName = it },
                        keyboardOptions = KeyboardOptions.Default.copy(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        ),
                        singleLine = true
                    )
                    TextField(
                        label = { Text(text = stringResource(Res.string.report_settings_new_report_description)) },
                        value = reportDescription,
                        onValueChange = { reportDescription = it },
                        keyboardOptions = KeyboardOptions.Default.copy(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        singleLine = false
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(Res.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val newPresenter = ReportPresenter(
                        reportType = reportType,
                        name = TextUI.StringText(reportName),
                        description = TextUI.StringText(reportDescription),
                        configName = Uuid.new().toString()
                    )
                    onConfirm(newPresenter)
                },
                enabled = reportName.isNotBlank() && reportDescription.isNotBlank()
            ) {
                Text(text = stringResource(Res.string.dialog_ok))
            }
        }
    )
}
