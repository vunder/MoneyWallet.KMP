package ru.alexeystarchikov.moneywallet.Reports.presentation

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter

@Composable
fun ReportSimpleSelector(
    modifier: Modifier = Modifier,
    selectedReport: ReportPresenter,
    reports: PersistentList<ReportPresenter>,
    onSelect: (ReportPresenter) -> Unit
) {
    Log.d("report", "ReportSimpleSelector with $selectedReport")
    var expanded by remember { mutableStateOf(false) }
    var size by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    Column(
        modifier = modifier
            .clickable { expanded = true }
    ) {
        Box(modifier = Modifier.onSizeChanged { size = it.width }) {
            Text(
                modifier = Modifier.offset(y = (-6).dp),
                text = selectedReport.name,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                modifier = Modifier.offset(x = 1.dp, y = 20.dp),
                text = selectedReport.description ?: "",
                style = MaterialTheme.typography.bodySmall
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown, contentDescription = null,
                modifier = Modifier.offset(x = with(density) { size.toDp() })
            )
        }

//                Text(
//                    text = selectedReport.name,
//                    style = MaterialTheme.typography.titleLarge
//                )
//                Text(
//                    text = selectedReport.description ?: "",
//                    style = MaterialTheme.typography.bodySmall
//                )
//            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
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
                        firstLine = report.name,
                        secondLine = report.description ?: "",
                        hasIcon = report.configName == selectedReport.configName && report.reportType == selectedReport.reportType
                    )
//                        ListItem(
//                            headlineContent = { Text(text = report.name) },
//                            supportingContent = { Text(text = report.description ?: "") },
//                            leadingContent = {
//                                if (report.configName == selectedReport.configName && report.reportType == selectedReport.reportType)
//                                    Icon(Icons.Default.CheckCircle, contentDescription = null)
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
private fun ReportSimpleItem(firstLine: String, secondLine: String, hasIcon: Boolean) {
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
