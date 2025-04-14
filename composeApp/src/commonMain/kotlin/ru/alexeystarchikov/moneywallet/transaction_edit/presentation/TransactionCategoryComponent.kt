package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.EmptyText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.SplitText
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.CategoryComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CategoryData

@Composable
fun TransactionCategoryComponent(
    value: State<CategoryData?>,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = produceState(initialValue = stringResource(Res.string.EmptyText), key1 = value.value) {
        this.value = when (val category = value.value) {
            is CategoryData.Category -> category.value.fullName
            is CategoryData.Transfer -> "[${category.account.name}]"
            is CategoryData.Splits -> getString(Res.string.SplitText)
            else -> getString(Res.string.EmptyText)
        }
    }

    CategoryComponent(
        modifier = modifier,
        valueText = c,
        onClick = onClick,
        onClear = onClear
    )
}