package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ProjectComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ProjectData

@Composable
fun TransactionProjectComponent(
    value: State<ProjectData?>,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localContext = LocalContext.current
    val pr = produceState(initialValue = localContext.getString(R.string.EmptyText), key1 = value.value) {
        this.value = when (val project = value.value) {
            is ProjectData.Project -> project.fullName
            is ProjectData.Splits -> localContext.getString(R.string.SplitText)
            else -> localContext.getString(R.string.EmptyText)
        }
    }

    ProjectComponent(
        modifier = modifier,
        valueText = pr,
        onClick = onClick,
        onClear = onClear
    )
}