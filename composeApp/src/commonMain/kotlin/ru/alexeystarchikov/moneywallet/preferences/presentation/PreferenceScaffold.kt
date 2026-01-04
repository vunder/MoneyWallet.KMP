package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferenceScaffold(
    title: String,
    onGoBack: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = {
//                        snackbarHostState.currentSnackbarData?.dismiss()
                        onGoBack()
                    }) {
                        Icon(
                            painterResource(Res.drawable.baseline_arrow_back_24),
                            contentDescription = null
                        )
                    }
                },
            )
        },
        content = content
    )
}
