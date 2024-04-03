package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import ru.alexeystarchikov.moneywallet.models.ReviewType

@Composable
fun TransactionsScreen(
    reviewType: ReviewType,
    onNavigateBack: () -> Unit
) {
    val navController = rememberNavController()

    TransactionsNavigation(
        modifier = Modifier.fillMaxSize(),
        navController = navController,
        onNavigateBack = onNavigateBack,
        reviewType = reviewType
    )
}
