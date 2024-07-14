package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.CategoryComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CategoryData

@Composable
fun TransactionCategoryComponent(
    value: State<CategoryData?>,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localContext = LocalContext.current
    val c = produceState(initialValue = localContext.getString(R.string.EmptyText), key1 = value.value) {
        this.value = when (val category = value.value) {
            is CategoryData.Category -> category.value.fullName
            is CategoryData.Transfer -> "[${category.account.name}]"
            is CategoryData.Splits -> localContext.getString(R.string.SplitText)
            else -> localContext.getString(R.string.EmptyText)
        }
    }

    CategoryComponent(
        modifier = modifier,
        valueText = c,
        onClick = onClick,
        onClear = onClear
    )
}