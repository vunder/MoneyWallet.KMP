package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_parameters_clear_database
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_parameters_data_separator
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_parameters_data_separator_empty_error
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_parameters_does_not_have_header_description
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_parameters_have_headers_line
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.dataImport.DataField
import ru.alexeystarchikov.moneywallet.dataImport.FieldPositionInfo
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun FileParametersStageScreen(
    viewModel: CsvImportViewModel,
    modifier: Modifier
) {
    val clearDatabase by viewModel.clearDatabase.collectAsState()
    val skipFirstRow by viewModel.skipFirstRow.collectAsState()
    val separator by viewModel.separator.collectAsState()
    val fieldsMapping by viewModel.fieldsMapping.collectAsState()

    FileParametersStageContent(
        modifier = modifier,
        clearDatabase = clearDatabase,
        onClearDatabase = viewModel::setClearDatabase,
        headerRow = skipFirstRow,
        onHeaderRow = viewModel::setSkipFirstRow,
        separator = separator,
        onSeparatorChange = viewModel::setSeparator,
        fieldMappings = fieldsMapping,
        onUpdatePosition = { position, field -> viewModel.setNewFieldPosition(position, field) }
    )
}

@Composable
private fun FileParametersStageContent(
    modifier: Modifier = Modifier,
    clearDatabase: Boolean,
    onClearDatabase: (Boolean) -> Unit,
    headerRow: Boolean,
    onHeaderRow: (Boolean) -> Unit,
    separator: String,
    onSeparatorChange: (String) -> Unit,
    fieldMappings: ImmutableList<FieldPositionInfo>,
    onUpdatePosition: (FieldPositionInfo, DataField) -> Unit
) {
    val widthModifier = Modifier.fillMaxWidth()
    Column(modifier = modifier) {
        Row(
            modifier = widthModifier.selectable(
                selected = false,
                onClick = { onClearDatabase(!clearDatabase) },
                role = Role.Checkbox
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = clearDatabase,
                onCheckedChange = null
            )
            Text(
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                text = stringResource(Res.string.prefs_database_import_from_csv_parameters_clear_database)
            )
        }

        Spacer(modifier = Modifier.size(16.dp))

        Row(
            modifier = widthModifier.selectable(
                selected = headerRow,
                onClick = { onHeaderRow(!headerRow) },
                role = Role.Checkbox
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = headerRow,
                onCheckedChange = null
            )
            Text(
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                text = stringResource(Res.string.prefs_database_import_from_csv_parameters_have_headers_line)
            )
        }

        Text(stringResource(Res.string.prefs_database_import_from_csv_parameters_does_not_have_header_description))

        Spacer(modifier = Modifier.size(16.dp))

        TextField(
            modifier = widthModifier,
            label = { Text(stringResource(Res.string.prefs_database_import_from_csv_parameters_data_separator)) },
            value = separator,
            onValueChange = onSeparatorChange,
            isError = separator.isEmpty(),
            supportingText = {
                if (separator.isEmpty())
                    Text(stringResource(Res.string.prefs_database_import_from_csv_parameters_data_separator_empty_error))
            }
        )

        Spacer(modifier = Modifier.size(16.dp))

        LazyColumn(modifier = widthModifier) {
            items(items = fieldMappings, contentType = { "field" }) {
                FieldMappingListItem(
                    item = it,
                    onClick = { field -> onUpdatePosition(it, field) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewFileParametersStageContent() {
    AppTheme {
        FileParametersStageContent(
            clearDatabase = true,
            onClearDatabase = {},
            headerRow = false,
            onHeaderRow = {},
            separator = ",",
            onSeparatorChange = {},
            fieldMappings = persistentListOf(
                FieldPositionInfo(0, DataField.Account, "A"),
                FieldPositionInfo(0, DataField.Category, "B"),
                FieldPositionInfo(0, DataField.Confirmation, "C"),
                FieldPositionInfo(0, DataField.Date, "D"),
            ),
            onUpdatePosition = { _, _ -> }
        )
    }
}
