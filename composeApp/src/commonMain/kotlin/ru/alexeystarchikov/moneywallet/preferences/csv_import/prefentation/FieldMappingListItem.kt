package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.dataImport.DataField
import ru.alexeystarchikov.moneywallet.dataImport.FieldPositionInfo
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun FieldMappingListItem(
    item: FieldPositionInfo,
    onClick: (DataField) -> Unit,
    modifier: Modifier = Modifier
) {
    var dropDownMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = item.value)

        Row(
            modifier = Modifier
                .clickable { dropDownMenu = true },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.padding(2.dp),
                text = item.field.name
            )
            Icon(painterResource(Res.drawable.baseline_arrow_drop_down_24), null)
            if (dropDownMenu) {
                DropdownMenu(expanded = dropDownMenu, onDismissRequest = { dropDownMenu = false }) {
                    DataField.entries.forEach { field ->
                        DropdownMenuItem(
                            text = { Text(field.name) },
                            onClick = {
                                dropDownMenu = false
                                onClick(field)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewFieldMappingListItem() {
    AppTheme {
        FieldMappingListItem(
            item = FieldPositionInfo(8, DataField.Amount, "Sum"),
            onClick = {},
            modifier = Modifier.width(300.dp)
        )
    }
}
