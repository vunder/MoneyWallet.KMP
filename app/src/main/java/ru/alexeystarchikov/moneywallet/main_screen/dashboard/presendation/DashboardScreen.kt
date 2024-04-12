package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.ExpenseCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.IncomeCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.TotalCard
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DashboardScreen() {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        val cardModifier = Modifier
            .weight(.5f)
            .padding(8.dp)
        Row(Modifier.fillMaxWidth()) {
            IncomeCard(modifier = cardModifier, title = "Dec 1", value = "$100.12", onClick = {})
            ExpenseCard(modifier = cardModifier, title = "Dec 1", value = "$-34.95", onClick = {})
        }
        Row {
            IncomeCard(modifier = cardModifier, title = "Week 15", value = "$100.12", onClick = {})
            ExpenseCard(
                modifier = cardModifier,
                title = "Week 15",
                value = "$-184.84",
                onClick = {}
            )
        }
        Row {
            IncomeCard(modifier = cardModifier, title = "Dec 2023", value = "$230.12", onClick = {})
            ExpenseCard(
                modifier = cardModifier,
                title = "Dec 2023",
                value = "$-784.17",
                onClick = {}
            )
        }
        TotalCard(modifier = Modifier.padding(8.dp), value = "$11873.66", onClick = {})
    }
}

@PreviewLightDark
@Composable
private fun PreviewDashboardScreen() {
    AppTheme {
        DashboardScreen()
    }
}
