package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.currencies.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.UUID

@Composable
fun CurrencyListScreen(
    onCurrencyEdit: (UUID) -> Unit
) {
    Log.d("", "composable CurrenciesScreen")
    val snackbarHostState = LocalSnackbarHostState.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { onCurrencyEdit(emptyGuid()) }) {
                Icon(Icons.Default.Add, "")
            }
        }
    ) { innerPaddings ->
        CurrenciesListContent(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
//                        currencies = currencies,
            onCurrencyEdit = onCurrencyEdit
        )
    }
}
