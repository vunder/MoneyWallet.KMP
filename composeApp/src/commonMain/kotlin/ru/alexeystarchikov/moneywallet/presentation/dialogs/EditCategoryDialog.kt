package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import moneywallet.composeapp.generated.resources.category_description
import moneywallet.composeapp.generated.resources.category_edit_category
import moneywallet.composeapp.generated.resources.category_name
import moneywallet.composeapp.generated.resources.category_new_category
import moneywallet.composeapp.generated.resources.category_type_expense
import moneywallet.composeapp.generated.resources.category_type_expense_short
import moneywallet.composeapp.generated.resources.category_type_income
import moneywallet.composeapp.generated.resources.category_type_income_short
import moneywallet.composeapp.generated.resources.category_type_subcategory
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_save
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCategoryDialog(
    n: String,
    d: String,
    i: Boolean?,
    p: CategoryUiModel?,
    categories: ImmutableList<CategoryUiModel>,
    onConfirm: (String, String, Boolean, CategoryUiModel?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(n) }
    var description by remember { mutableStateOf(d) }
    var type by remember {
        mutableStateOf(
            when {
                p != null -> 2
                i == true -> 0
                i == false -> 1
                else -> null
            }
        )
    }
    var parent by remember(p, categories) { mutableStateOf(p ?: categories.firstOrNull()) }
    val scrollState = rememberScrollState()
    LaunchedEffect(parent) {
        scrollState.scrollTo(categories.indexOfFirst { it == parent }.coerceAtLeast(0))
    }

    BasicAlertDialog(
        properties = DialogProperties(dismissOnClickOutside = true),
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(if (n.isBlank()) Res.string.category_new_category else Res.string.category_edit_category),
                style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface)
            )

            Spacer(Modifier.size(8.dp))

            Column {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.category_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                TextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(Res.string.category_description)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
            }

            Spacer(Modifier.size(16.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.RadioButton,
                        onClick = { type = 0 })
                    .padding(vertical = 8.dp)
            ) {
                RadioButton(selected = type == 0, onClick = null)
                Spacer(Modifier.size(4.dp))
                Text(stringResource(Res.string.category_type_income))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.RadioButton,
                        onClick = { type = 1 })
                    .padding(vertical = 8.dp)
            ) {
                RadioButton(selected = type == 1, onClick = null)
                Spacer(Modifier.size(4.dp))
                Text(stringResource(Res.string.category_type_expense))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.RadioButton,
                        onClick = { type = 2 })
                    .padding(vertical = 8.dp)
            ) {
                RadioButton(selected = type == 2, onClick = null)
                Spacer(Modifier.size(4.dp))
                Text(stringResource(Res.string.category_type_subcategory))
            }

            var expanded by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = type == 2, onClick = { expanded = true })
                    .padding(8.dp)
                    .alpha(if (type == 2) 1f else .4f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = parent?.name ?: "",
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                )
                Row {
                    Text(
                        text = stringResource(
                            if (parent is CategoryUiModel.IncomeCategoryUiModel)
                                Res.string.category_type_income_short
                            else
                                Res.string.category_type_expense_short
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (parent is CategoryUiModel.IncomeCategoryUiModel) customColors.amountPositiveColor else customColors.amountNegativeColor,
                        )
                    )
                    Icon(
                        painterResource(Res.drawable.baseline_arrow_drop_down_24),
                        contentDescription = null
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                scrollState = scrollState
            ) {
                categories.forEach { category ->
                    CategoryItem(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        name = category.name,
                        isIncome = category is CategoryUiModel.IncomeCategoryUiModel,
                        emphasize = false,
                        onClick = {
                            parent = category
                            expanded = false
                        }
                    )
                }
            }

            Spacer(Modifier.size(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
                TextButton(
                    onClick = {
                        onConfirm(
                            name,
                            description,
                            if (type == 2) parent is CategoryUiModel.IncomeCategoryUiModel else type == 0,
                            if (type == 2) parent else null
                        )
                    },
                    enabled = name.isNotBlank() && type != null && (type != 2 || parent != null)
                ) {
                    Text(stringResource(Res.string.dialog_save))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewEditCategoryDialog() {
    AppTheme {
        EditCategoryDialog(
            "Mobile",
            "Mobile phone",
            false,
            null,
            persistentListOf(),
            { _, _, _, _ -> },
            {}
        )
    }
}
