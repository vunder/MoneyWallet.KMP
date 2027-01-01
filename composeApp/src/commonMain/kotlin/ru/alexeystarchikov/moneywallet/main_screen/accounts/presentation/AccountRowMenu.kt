package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.round
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_actions
import moneywallet.composeapp.generated.resources.account_details_show_details
import moneywallet.composeapp.generated.resources.baseline_more_vert_24
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import moneywallet.projection.generated.resources.projection
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText

private val MinButtonWidth = 24.dp

/** What can be done with an account from the list: in the long press sheet and in the mouse menu */
data class AccountActions(
    val onProjection: (AccountUiModel) -> Unit,
    val onDetails: (AccountUiModel) -> Unit,
    val onEdit: (AccountUiModel) -> Unit,
    val onDelete: (AccountUiModel) -> Unit
)

/**
 * Adds a menu with [actions] to an account [row]: on right click, and under a ⋮ button shown while the mouse is over
 * the row. The dots of the button are inside the [endPadding] of the row, so nothing moves when it appears.
 */
@Composable
internal fun AccountMouseMenu(
    account: AccountUiModel,
    actions: AccountActions,
    endPadding: Dp,
    row: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    var isButtonMenuOpen by remember { mutableStateOf(false) }
    var isRightClickMenuOpen by remember { mutableStateOf(false) }
    var rightClickPosition by remember { mutableStateOf(IntOffset.Zero) }
    Box(
        Modifier
            .hoverable(interactionSource)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        // Before the row gets it, or it would be a usual click there
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            event.changes.forEach { it.consume() }
                            rightClickPosition = event.changes.first().position.round()
                            isRightClickMenuOpen = true
                        }
                    }
                }
            }
    ) {
        row()
        if (isHovered || isButtonMenuOpen)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(max(endPadding, MinButtonWidth))
                    .height(40.dp)
                    .clickable(role = Role.Button) { isButtonMenuOpen = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(Res.drawable.baseline_more_vert_24),
                    contentDescription = stringResource(Res.string.account_actions),
                    modifier = Modifier.requiredSize(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AccountMenu(account, actions, isButtonMenuOpen, onDismiss = { isButtonMenuOpen = false })
            }
        Box(Modifier.offset { rightClickPosition }) {
            AccountMenu(account, actions, isRightClickMenuOpen, onDismiss = { isRightClickMenuOpen = false })
        }
    }
}

@Composable
private fun AccountMenu(
    account: AccountUiModel,
    actions: AccountActions,
    isOpen: Boolean,
    onDismiss: () -> Unit
) {
    DropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        @Composable
        fun Item(text: String, action: (AccountUiModel) -> Unit) = DropdownMenuItem(
            text = { ContextMenuText(text) },
            onClick = {
                onDismiss()
                action(account)
            }
        )
        if (account.hasProjection)
            Item(stringResource(moneywallet.projection.generated.resources.Res.string.projection), actions.onProjection)
        if (account.details.isNotEmpty())
            Item(stringResource(Res.string.account_details_show_details), actions.onDetails)
        Item(stringResource(Res.string.budget_edit), actions.onEdit)
        Item(stringResource(Res.string.budget_delete), actions.onDelete)
    }
}
