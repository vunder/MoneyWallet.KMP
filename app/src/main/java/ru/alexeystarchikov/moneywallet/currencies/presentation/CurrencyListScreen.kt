package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.UUID

@Composable
fun CurrencyListScreen(
    viewModel: CurrencyListViewModel,
    onCurrencyEdit: (UUID) -> Unit
) {
    Log.d("", "composable CurrenciesScreen")

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(onClick = { onCurrencyEdit(emptyGuid()) }) {
                Icon(Icons.Default.Add, "")
            }
        }
    ) { innerPaddings ->
        CurrenciesListContent(
            viewModel = viewModel,
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
//                        currencies = currencies,
            onCurrencyEdit = onCurrencyEdit
        )
    }
}
