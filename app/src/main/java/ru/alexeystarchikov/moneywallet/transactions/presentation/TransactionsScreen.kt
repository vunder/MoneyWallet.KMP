package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.rememberNavController
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

val LocalSnackbarHostState =
    staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    reviewType: ReviewType,
    onNavigateBack: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        val getTitleResId = remember(reviewType) {
                            when (reviewType) {
                                ReviewType.DayIncome -> R.string.review_title_day_incomes
                                ReviewType.DayExpense -> R.string.review_title_day_expenses
                                ReviewType.WeekIncome -> R.string.review_title_week_incomes
                                ReviewType.WeekExpense -> R.string.review_title_week_expenses
                                ReviewType.MonthIncome -> R.string.review_title_month_incomes
                                ReviewType.MonthExpense -> R.string.review_title_month_expenses
                                ReviewType.YearIncome -> R.string.review_title_year_incomes
                                ReviewType.YearExpense -> R.string.review_title_year_expenses
                                ReviewType.Total -> R.string.review_title_all_transactions
                            }
                        }

                        Text(text = stringResource(id = getTitleResId))
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            if (!navController.popBackStack())
                                onNavigateBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    },
                )
            }
        ) { innerPaddings ->
            TransactionsListNavigation(
                modifier = Modifier.padding(innerPaddings),
                navController = navController,
                onNavigateBack = onNavigateBack
            )
        }
    }
}
