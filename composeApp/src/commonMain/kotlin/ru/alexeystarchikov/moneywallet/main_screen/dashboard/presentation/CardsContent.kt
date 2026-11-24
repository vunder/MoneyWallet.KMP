package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.review_week_text
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.cards.ExpenseCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.cards.IncomeCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation.cards.TotalCard
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration

@Composable
fun CardsContent(
    state: State<DashboardValuesState>,
    format: (BigDecimal) -> String,
    onCardClick: (ReviewType) -> Unit
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val deviceConfiguration =
        remember(windowSizeClass) { DeviceConfiguration.fromWindowSizeClass(windowSizeClass) }
    // Hoisted above the portrait/landscape branch so rotation (a branch swap on iOS) keeps it.
    val animatedTargets = rememberAnimatedTargets()
    Column(Modifier.fillMaxWidth()) {
        if (deviceConfiguration == DeviceConfiguration.MOBILE_PORTRAIT || deviceConfiguration == DeviceConfiguration.TABLET_PORTRAIT) {
            PortraitCards(state = state.value, format = format, onCardClick = onCardClick, animatedTargets = animatedTargets)
        } else {
            LandscapeCards(state = state.value, format = format, onCardClick = onCardClick, animatedTargets = animatedTargets)
        }
    }
}

@Composable
private fun PortraitCards(
    state: DashboardValuesState,
    format: (BigDecimal) -> String,
    onCardClick: (ReviewType) -> Unit,
    animatedTargets: AnimatedTargets
) {
    Row(Modifier.fillMaxWidth()) {
        val cardModifier = Modifier
            .weight(.5f)
            .padding(8.dp)
        val di by animateBigDecimal(state.dailyIncome, "dailyIncome", animatedTargets)
        IncomeCard(
            modifier = cardModifier,
            title = state.dailyTitle,
            value = { format(di) },
            onClick = { onCardClick(ReviewType.DayIncome) }
        )
        val de by animateBigDecimal(state.dailyExpense, "dailyExpense", animatedTargets)
        ExpenseCard(
            modifier = cardModifier,
            title = state.dailyTitle,
            value = { format(de) },
            onClick = { onCardClick(ReviewType.DayExpense) }
        )
    }

    Row {
        val cardModifier = Modifier
            .weight(.5f)
            .padding(8.dp)
        val wi by animateBigDecimal(state.weeklyIncome, "weeklyIncome", animatedTargets)
        IncomeCard(
            modifier = cardModifier,
            title = stringResource(Res.string.review_week_text, state.weekNumber),
            value = { format(wi) },
            onClick = { onCardClick(ReviewType.WeekIncome) }
        )
        val we by animateBigDecimal(state.weeklyExpense, "weeklyExpense", animatedTargets)
        ExpenseCard(
            modifier = cardModifier,
            title = stringResource(Res.string.review_week_text, state.weekNumber),
            value = { format(we) },
            onClick = { onCardClick(ReviewType.WeekExpense) }
        )
    }

    Row {
        val cardModifier = Modifier
            .weight(.5f)
            .padding(8.dp)
        val mi by animateBigDecimal(state.monthlyIncome, "monthlyIncome", animatedTargets)
        IncomeCard(
            modifier = cardModifier,
            title = state.monthTitle,
            value = { format(mi) },
            onClick = { onCardClick(ReviewType.MonthIncome) }
        )
        val me by animateBigDecimal(state.monthlyExpense, "monthlyExpense", animatedTargets)
        ExpenseCard(
            modifier = cardModifier,
            title = state.monthTitle,
            value = { format(me) },
            onClick = { onCardClick(ReviewType.MonthExpense) }
        )
    }

    if (state.showAnnualValue) {
        Row {
            val cardModifier = Modifier
                .weight(.5f)
                .padding(8.dp)
            val yi by animateBigDecimal(state.yearlyIncome, "yearlyIncome", animatedTargets)
            IncomeCard(
                modifier = cardModifier,
                title = state.yearlyTitle,
                value = { format(yi) },
                onClick = { onCardClick(ReviewType.YearIncome) }
            )
            val ye by animateBigDecimal(state.yearlyExpense, "yearlyExpense", animatedTargets)
            ExpenseCard(
                modifier = cardModifier,
                title = state.yearlyTitle,
                value = { format(ye) },
                onClick = { onCardClick(ReviewType.YearExpense) }
            )
        }
    }

    val t by animateBigDecimal(state.total, "total", animatedTargets)
    TotalCard(
        modifier = Modifier.padding(8.dp),
        value = { format(t) },
        onClick = { onCardClick(ReviewType.Total) }
    )
}

@Composable
private fun LandscapeCards(
    state: DashboardValuesState,
    format: (BigDecimal) -> String,
    onCardClick: (ReviewType) -> Unit,
    animatedTargets: AnimatedTargets
) {
    Row(Modifier.fillMaxWidth()) {
        val cardModifier = Modifier
            .weight(.5f)
            .padding(8.dp)
        val di by animateBigDecimal(state.dailyIncome, "dailyIncome", animatedTargets)
        IncomeCard(
            modifier = cardModifier,
            title = state.dailyTitle,
            value = { format(di) },
            onClick = { onCardClick(ReviewType.DayIncome) }
        )
        val wi by animateBigDecimal(state.weeklyIncome, "weeklyIncome", animatedTargets)
        IncomeCard(
            modifier = cardModifier,
            title = stringResource(Res.string.review_week_text, state.weekNumber),
            value = { format(wi) },
            onClick = { onCardClick(ReviewType.WeekIncome) }
        )
        val mi by animateBigDecimal(state.monthlyIncome, "monthlyIncome", animatedTargets)
        IncomeCard(
            modifier = cardModifier,
            title = state.monthTitle,
            value = { format(mi) },
            onClick = { onCardClick(ReviewType.MonthIncome) }
        )
    }

    Row {
        val cardModifier = Modifier
            .weight(.5f)
            .padding(8.dp)
        val de by animateBigDecimal(state.dailyExpense, "dailyExpense", animatedTargets)
        ExpenseCard(
            modifier = cardModifier,
            title = state.dailyTitle,
            value = { format(de) },
            onClick = { onCardClick(ReviewType.DayExpense) }
        )
        val we by animateBigDecimal(state.weeklyExpense, "weeklyExpense", animatedTargets)
        ExpenseCard(
            modifier = cardModifier,
            title = stringResource(Res.string.review_week_text, state.weekNumber),
            value = { format(we) },
            onClick = { onCardClick(ReviewType.WeekExpense) }
        )
        val me by animateBigDecimal(state.monthlyExpense, "monthlyExpense", animatedTargets)
        ExpenseCard(
            modifier = cardModifier,
            title = state.monthTitle,
            value = { format(me) },
            onClick = { onCardClick(ReviewType.MonthExpense) }
        )
    }

    if (state.showAnnualValue) {
        Row {
            val cardModifier = Modifier
                .weight(.5f)
                .padding(8.dp)
            val yi by animateBigDecimal(state.yearlyIncome, "yearlyIncome", animatedTargets)
            IncomeCard(
                modifier = cardModifier,
                title = state.yearlyTitle,
                value = { format(yi) },
                onClick = { onCardClick(ReviewType.YearIncome) }
            )
            val ye by animateBigDecimal(state.yearlyExpense, "yearlyExpense", animatedTargets)
            ExpenseCard(
                modifier = cardModifier,
                title = state.yearlyTitle,
                value = { format(ye) },
                onClick = { onCardClick(ReviewType.YearExpense) }
            )
        }
    }

    val t by animateBigDecimal(state.total, "total", animatedTargets)
    TotalCard(
        modifier = Modifier.padding(8.dp),
        value = { format(t) },
        onClick = { onCardClick(ReviewType.Total) }
    )
}

@Preview
@Composable
private fun PreviewPortraitCards() {
    AppTheme {
        Column {
            PortraitCards(
                state = DashboardValuesState.Empty,
                format = { "$$it" },
                onCardClick = {},
                animatedTargets = rememberAnimatedTargets())
        }
    }
}

@Preview
@Composable
private fun PreviewLandscapeCards() {
    AppTheme {
        Column {
            LandscapeCards(
                state = DashboardValuesState.Empty,
                format = { "$$it" },
                onCardClick = {},
                animatedTargets = rememberAnimatedTargets())
        }
    }
}
