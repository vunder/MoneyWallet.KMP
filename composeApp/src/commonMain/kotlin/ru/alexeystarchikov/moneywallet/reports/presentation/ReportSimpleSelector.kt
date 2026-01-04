package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter

@Composable
fun ReportSimpleSelector(
    modifier: Modifier = Modifier,
    selectedReport: ReportPresenter,
    reports: ImmutableList<ReportPresenter>,
    onSelect: (ReportPresenter) -> Unit
) {
    Log.d("report", "ReportSimpleSelector with $selectedReport")
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clickable { expanded = true }
            .padding(vertical = 8.dp)
    ) {
        Row {
            Column {
                Text(
                    text = selectedReport.name.text(),
                    style = MaterialTheme.typography.titleLarge
                )
                val description = selectedReport.description.text()
                if (description.isNotBlank())
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall
                    )
            }
            Icon(
                painterResource(Res.drawable.baseline_arrow_drop_down_24),
                contentDescription = null
            )
        }
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
        properties = PopupProperties(dismissOnBackPress = true)
    ) {
        reports.forEach { report ->
            DropdownMenuItem(
                modifier = Modifier.fillMaxWidth(),
                enabled = report.configName != selectedReport.configName || report.reportType != selectedReport.reportType,
                text = {
                    ReportSimpleItem(
                        firstLine = report.name.text(),
                        secondLine = report.description.text(),
//                        hasIcon = report.configName == selectedReport.configName && report.reportType == selectedReport.reportType
                    )
//                        ListItem(
//                            headlineContent = { Text(text = report.name) },
//                            supportingContent = { Text(text = report.description ?: "") },
//                            leadingContent = {
//                                if (report.configName == selectedReport.configName && report.reportType == selectedReport.reportType)
//                                    Icon(painterResource(Res.drawable.baseline_check_circle_24), contentDescription = null)
//                            }
//                        )
                },
                onClick = {
                    expanded = false
                    onSelect(report)
                }
            )
        }
    }
}

@Composable
private fun ReportSimpleItem(firstLine: String, secondLine: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = firstLine,
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = secondLine,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview
@Composable
private fun PreviewReportSimpleItem() {
    AppTheme {
        ReportSimpleItem("Report", "Some repost description")
    }
}
