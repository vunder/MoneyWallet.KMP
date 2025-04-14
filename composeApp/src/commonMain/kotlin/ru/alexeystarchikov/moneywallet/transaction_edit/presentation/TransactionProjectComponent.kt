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
import ru.alexeystarchikov.moneywallet.presentation.ProjectComponent
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ProjectData

@Composable
fun TransactionProjectComponent(
    value: State<ProjectData?>,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pr = produceState(initialValue = stringResource(Res.string.EmptyText), key1 = value.value) {
        this.value = when (val project = value.value) {
            is ProjectData.Project -> project.fullName
            is ProjectData.Splits -> getString(Res.string.SplitText)
            else -> getString(Res.string.EmptyText)
        }
    }

    ProjectComponent(
        modifier = modifier,
        valueText = pr,
        onClick = onClick,
        onClear = onClear
    )
}