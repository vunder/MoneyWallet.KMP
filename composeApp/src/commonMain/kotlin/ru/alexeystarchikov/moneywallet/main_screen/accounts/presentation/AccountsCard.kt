package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_down_24
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_up_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import kotlin.uuid.Uuid

private val CardRadius = 16.dp
private val BorderWidth = 1.dp

/** FAB (56 dp) with margins, so the last row can be scrolled above it */
internal val FabClearance = 88.dp

/** Space above every card and between columns of cards */
internal val CardSpacing = 12.dp

// The list pane next to details has narrower cards than most phones
private val MaxCompactCardWidth = 280.dp
private val MaxNarrowCardWidth = 320.dp
private val MaxNarrowCardAmountWidth = 110.dp

/**
 * Whether the [amount] goes under the name, so that the name stays readable: always in the narrowest cards,
 * and only when the amount is long in slightly wider ones
 */
@Composable
internal fun isAmountUnderName(amount: String, cardWidth: Dp): Boolean {
    if (cardWidth < MaxCompactCardWidth) return true
    if (cardWidth >= MaxNarrowCardWidth) return false
    val style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
    val amountWidth = rememberTextMeasurer().measure(amount, style, maxLines = 1).size.width
    return with(LocalDensity.current) { amountWidth.toDp() } > MaxNarrowCardAmountWidth
}

/** Space around the accounts */
internal val ScreenPadding = 16.dp

/**
 * A part of an outlined card that is split between several lazy list items, so its rows stay lazy.
 * The [isFirst] part has the top corners and border, the [isLast] one the bottom ones.
 */
@Composable
internal fun Modifier.cardPart(isFirst: Boolean, isLast: Boolean): Modifier {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val top = if (isFirst) CardRadius else 0.dp
    val bottom = if (isLast) CardRadius else 0.dp
    return this
        .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        .drawWithContent {
            drawContent()
            // The outline of the whole card; sides that belong to other parts are outside of the clip
            val stroke = BorderWidth.toPx()
            val radius = CardRadius.toPx()
            val outlineTop = if (isFirst) stroke / 2 else -2 * radius
            val outlineBottom = if (isLast) size.height - stroke / 2 else size.height + 2 * radius
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(stroke / 2, outlineTop),
                size = Size(size.width - stroke, outlineBottom - outlineTop),
                cornerRadius = CornerRadius(radius - stroke / 2),
                style = Stroke(stroke)
            )
        }
}

/**
 * What all account rows of a screen have in common. The row of [openAccountId] is highlighted.
 * [actions]: mouse menu of a row, its ⋮ button is in the [endPadding].
 */
internal data class AccountRowsConfig(
    val openAccountId: Uuid?,
    val onClick: (AccountUiModel) -> Unit,
    val onLongClick: (AccountUiModel) -> Unit,
    val actions: AccountActions?,
    val cardWidth: Dp,
    val endPadding: Dp = AccountRowPadding
)

/** Account rows of one card. [hasHeader]: the card starts with a [CollapsibleCardHeader]. */
internal fun LazyListScope.accountRows(
    rows: List<AccountRowUiModel>,
    key: (AccountRowUiModel) -> Any,
    hasHeader: Boolean,
    config: AccountRowsConfig
) = itemsIndexed(
    items = rows,
    key = { _, row -> key(row) },
    contentType = { _, row -> row.account.type }
) { index, row ->
    AccountCardRow(
        row = row,
        index = index,
        count = rows.size,
        hasHeader = hasHeader,
        config = config,
        modifier = Modifier.animateItem()
    )
}

/** Row [index] of a card with [count] rows */
@Composable
internal fun AccountCardRow(
    row: AccountRowUiModel,
    index: Int,
    count: Int,
    hasHeader: Boolean,
    config: AccountRowsConfig,
    modifier: Modifier = Modifier
) {
    Column(modifier.cardPart(isFirst = index == 0 && !hasHeader, isLast = index == count - 1)) {
        // The header has its own full width divider
        if (index > 0)
            HorizontalDivider(
                modifier = Modifier.padding(start = AccountRowTextStart, end = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        val accountRow = @Composable {
            AccountRow(
                row = row,
                isSelected = row.account.id == config.openAccountId,
                isCompact = isAmountUnderName(row.account.balance.text, config.cardWidth),
                onClick = { config.onClick(row.account) },
                onLongClick = { config.onLongClick(row.account) },
                endPadding = config.endPadding,
                sharedModifiers = accountSharedModifiers(row.account.id)
            )
        }
        if (config.actions != null) AccountMouseMenu(row.account, config.actions, config.endPadding, accountRow)
        else accountRow()
    }
}

/**
 * Header of a card whose rows are shown only when it [isExpanded]; [hasRows]: false - nothing to show under it.
 * [subtitle] is under the [title].
 */
@Composable
internal fun CollapsibleCardHeader(
    title: String,
    isExpanded: Boolean,
    hasRows: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val isRowsShown = isExpanded && hasRows
    Column(modifier.padding(top = CardSpacing).cardPart(isFirst = true, isLast = !isRowsShown)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .semantics {
                    if (isExpanded) collapse { onToggle(); true }
                    else expand { onToggle(); true }
                }
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(
                    if (isExpanded) Res.drawable.baseline_keyboard_arrow_up_24
                    else Res.drawable.baseline_keyboard_arrow_down_24
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                subtitle()
            }
            trailing()
        }
        if (isRowsShown)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
