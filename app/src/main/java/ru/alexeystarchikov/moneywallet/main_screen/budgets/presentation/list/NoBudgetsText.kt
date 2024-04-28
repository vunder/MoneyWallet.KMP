package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R

@Composable
fun NoBudgetsText() {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 50.dp),
        text = stringResource(id = R.string.budget_no_budgets),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.displaySmall
    )
}
