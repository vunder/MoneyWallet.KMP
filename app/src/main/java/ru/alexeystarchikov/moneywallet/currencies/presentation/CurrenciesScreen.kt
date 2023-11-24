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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import ru.alexeystarchikov.moneywallet.currencies.Screen
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid

@Composable
fun CurrenciesScreen(navController: NavHostController) {
    Log.d("", "composable CurrenciesScreen")
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                navController.navigate(Screen.CurrencyEditScreen.withArgs(emptyGuid().asString()))
            }) {
                Icon(Icons.Default.Add, "")
            }
        }
    ) { innerPaddings ->
        CurrenciesListContent(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxSize(),
//                        currencies = currencies,
            snackbarHostState = snackbarHostState,
            onCurrencyEdit = {
                navController.navigate(Screen.CurrencyEditScreen.withArgs(it.asString()))
            }
        )
    }
}
