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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.edit_split_title
import moneywallet.composeapp.generated.resources.new_split_title
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.CategoryComponent
import ru.alexeystarchikov.moneywallet.presentation.MemoComponent
import ru.alexeystarchikov.moneywallet.presentation.ProjectComponent

@Composable
fun SplitEditDialogContent(
    isNew: Boolean,
    categoryName: State<String?>,
    onCategoryClick: () -> Unit,
    onCategoryClear: () -> Unit,
    projectName: State<String?>,
    onProjectClick: () -> Unit,
    onProjectClear: () -> Unit,
    amount: State<String>,
    onAmountClick: () -> Unit,
    memo: State<String>,
    onMemoChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    Surface {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(
                    if (isNew)
                        Res.string.new_split_title
                    else
                        Res.string.edit_split_title
                ),
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.size(16.dp))

            CategoryComponent(
                valueText = categoryName,
                onClick = {
                    focusManager.clearFocus()
                    onCategoryClick()
                },
                onClear = {
                    focusManager.clearFocus()
                    onCategoryClear()
                }
            )
            ProjectComponent(
                valueText = projectName,
                onClick = {
                    focusManager.clearFocus()
                    onProjectClick()
                },
                onClear = {
                    focusManager.clearFocus()
                    onProjectClear()
                }
            )
            AmountComponent(
                amountText = amount,
                onClick = {
                    focusManager.clearFocus()
                    onAmountClick()
                }
            )
            MemoComponent(
                modifier = Modifier.fillMaxWidth(),
                value = memo,
                onChange = onMemoChange
            )

            Spacer(Modifier.size(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }

                TextButton(onClick = onSave) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        }
    }
}
