package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import ru.alexeystarchikov.moneywallet.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.CategoryComponent
import ru.alexeystarchikov.moneywallet.presentation.MemoComponent
import ru.alexeystarchikov.moneywallet.presentation.ProjectComponent

@Composable
fun SplitEditDialogContent(
    isNew: Boolean,
    category: State<CategoryUiModel>,
    onCategoryClick: () -> Unit,
    onCategoryClear: () -> Unit,
    project: State<ProjectUiModel?>,
    onProjectClick: () -> Unit,
    onProjectClear: () -> Unit,
    amount: State<String>,
    onAmountClick: () -> Unit,
    memo: State<String>,
    onMemoChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    Surface {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = if(isNew) R.string.new_split_title else R.string.edit_split_title),
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.size(16.dp))

            CategoryComponent(
                valueText = if (category.value is CategoryUiModel.Empty)
                    stringResource(id = R.string.EmptyText)
                else
                    category.value.fullName,
                onClick = onCategoryClick,
                onClear = onCategoryClear
            )
            ProjectComponent(
                valueText = if (project.value == null)
                    stringResource(id = R.string.EmptyText)
                else
                    project.value!!.name,
                onClick = onProjectClick,
                onClear = onProjectClear
            )
            AmountComponent(amountText = amount.value, onClick = onAmountClick)
            MemoComponent(value = memo, onChange = onMemoChange)

            Spacer(Modifier.size(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(id = R.string.dialog_cancel))
                }

                TextButton(onClick = onSave) {
                    Text(stringResource(id = R.string.dialog_ok))
                }
            }
        }
    }
}