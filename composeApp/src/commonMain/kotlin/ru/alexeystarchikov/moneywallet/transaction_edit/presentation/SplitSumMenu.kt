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
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.ic_sum_add_black_24dp
import moneywallet.composeapp.generated.resources.ic_sum_black_24dp
import moneywallet.composeapp.generated.resources.ic_sum_change_black_24dp
import moneywallet.composeapp.generated.resources.ic_sum_equals_black_24dp
import moneywallet.composeapp.generated.resources.new_split_title
import moneywallet.composeapp.generated.resources.splits_change_transaction_amount
import moneywallet.composeapp.generated.resources.splits_distribute_remainder
import moneywallet.composeapp.generated.resources.splits_remainder
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText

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
                painterResource(Res.drawable.ic_sum_black_24dp),
                stringResource(Res.string.splits_remainder)
            )
        }
    }
    DropdownMenu(
        expanded = showSplitsDropDown,
        onDismissRequest = { showSplitsDropDown = false }
    ) {
        DropdownMenuItem(
            leadingIcon = { Icon(painterResource(Res.drawable.ic_sum_equals_black_24dp), null) },
            text = { ContextMenuText(stringResource(Res.string.splits_distribute_remainder)) },
            onClick = {
                showSplitsDropDown = false
                onShareRemain()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(painterResource(Res.drawable.ic_sum_change_black_24dp), null) },
            text = { ContextMenuText(stringResource(Res.string.splits_change_transaction_amount)) },
            onClick = {
                showSplitsDropDown = false
                onChangeAmount()
            }
        )
        DropdownMenuItem(
            leadingIcon = { Icon(painterResource(Res.drawable.ic_sum_add_black_24dp), null) },
            text = { ContextMenuText(stringResource(Res.string.new_split_title)) },
            onClick = {
                showSplitsDropDown = false
                onNewSplit()
            }
        )
    }
}