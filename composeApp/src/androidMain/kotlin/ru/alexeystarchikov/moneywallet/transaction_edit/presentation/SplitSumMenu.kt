package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.transactions.presentation.ContextMenuText

@Composable
fun SplitSumMenu(
    pagerState: PagerState,
    hasRemain: State<Boolean>,
    onShareRemain: () -> Unit,
    onChangeAmount: () -> Unit,
    onNewSplit: () -> Unit
) {
    var showSplitsDropDown by remember { mutableStateOf(false) }
    val visible = pagerState.currentPage == 1 && hasRemain.value
    AnimatedVisibility(visible = visible) {
        IconButton(onClick = { showSplitsDropDown = true }) {
            Icon(
                painterResource(id = R.drawable.ic_sum_black_24dp),
                stringResource(id = R.string.splits_remainder)
            )
        }
    }
    DropdownMenu(
        expanded = showSplitsDropDown,
        onDismissRequest = { showSplitsDropDown = false }
    ) {
        DropdownMenuItem(
            leadingIcon = { Icon(painterResource(id = R.drawable.ic_sum_equals_black_24dp), null) },
            text = { ContextMenuText(stringResource(id = R.string.splits_distribute_remainder)) },
            onClick = {
                showSplitsDropDown = false
                onShareRemain()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(painterResource(id = R.drawable.ic_sum_change_black_24dp), null) },
            text = { ContextMenuText(stringResource(id = R.string.splits_change_transaction_amount)) },
            onClick = {
                showSplitsDropDown = false
                onChangeAmount()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(painterResource(id = R.drawable.ic_sum_add_black_24dp), null) },
            text = { ContextMenuText(stringResource(id = R.string.new_split_title)) },
            onClick = {
                showSplitsDropDown = false
                onNewSplit()
            }
        )
    }
}