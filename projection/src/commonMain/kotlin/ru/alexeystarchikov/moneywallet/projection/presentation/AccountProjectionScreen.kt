package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.projection.generated.resources.Res
import moneywallet.projection.generated.resources.baseline_keyboard_double_arrow_right_24
import moneywallet.projection.generated.resources.projection
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.projection.application.AccountProjectionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountProjectionScreen(
    viewModel: AccountProjectionViewModel,
    onGoBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    val accountName by viewModel.accountName.collectAsState()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = stringResource(Res.string.projection))
                        Icon(
                            painterResource(Res.drawable.baseline_keyboard_double_arrow_right_24),
                            null,
//                                tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Text(text = accountName)
                    }
                },
                navigationIcon = { BackNavigationButton(onClick = onGoBack) },
                actions = {
                    ProjectionSliderMenu(viewModel.period, viewModel::setFactor)
                }
            )
        }
    ) { contentPadding ->
        val projection by viewModel.projection.collectAsState(initial = persistentListOf())

        AccountProjectionContent(
            modifier = Modifier.padding(contentPadding),
            projection = projection
        )
    }
}
