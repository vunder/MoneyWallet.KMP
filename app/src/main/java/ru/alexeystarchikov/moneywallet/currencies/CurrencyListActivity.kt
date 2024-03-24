package ru.alexeystarchikov.moneywallet.currencies

import android.os.Bundle
import androidx.compose.runtime.Composable
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrenciesScreen

@AndroidEntryPoint
class CurrencyListActivity : ComposableActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.title_activity_currencies)
    }

    @Composable
    override fun ScreenContent() {
        CurrenciesScreen(
            onNavigate = { screenLogger.pageStart(it, it) },
            onNavigateBack = { onBackPressedDispatcher.onBackPressed() }
        )
    }
}
