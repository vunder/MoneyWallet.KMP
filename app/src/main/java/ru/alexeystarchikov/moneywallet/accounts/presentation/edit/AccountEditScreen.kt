package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.ByteArrayWrapper
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditScreen(
    viewModel: AccountEditViewModel,
    onGoBack: () -> Unit
) {
    // val snackbarHostState = LocalSnackbarHostState.current
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val isNewBudget by viewModel.isNewAccount.collectAsState()
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(id = if (isNewBudget) R.string.account_create_title else R.string.account_edit_title)) },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            val localContext = LocalContext.current
            val coroutineScope = rememberCoroutineScope()

            FloatingActionButton(onClick = {
//                if (viewModel.name.isEmpty())
//                    coroutineScope.launch {
//                        snackbarHostState.showSnackbar(localContext.getString(R.string.budget_name_empty))
//                    }
//                else if (viewModel.isCategoriesEmpty())
//                    coroutineScope.launch {
//                        snackbarHostState.showSnackbar(localContext.getString(R.string.budget_categories_empty_message))
//                    }
//                else {
                viewModel.save(localContext)
                onGoBack()
//                }
            }) {
                Icon(Icons.Default.Save, null)
            }
        }
    ) { contentPadding ->
        val currencies by viewModel.currencies.collectAsState()

        AccountEditContent(
            modifier = Modifier
                .padding(contentPadding)
                .padding(16.dp),
            image = ByteArrayWrapper(null),
            onImageChange = { /*TODO*/ },
            onClearImage = { /*TODO*/ },
            type = AccountType.Cash,
            onTypeChange = {},
            name = "",
            onNameChange = {},
            currency = CurrencyUiModel(UUID.randomUUID(), "", "", ""),
            currencies = currencies,
            onCurrencyChange = {},
            balance = "",
            onBalanceClick = { /*TODO*/ },
            isOpen = true,
            onOpenChange = {},
            consider = true,
            onConsiderChange = {},
            description = "",
            onDescriptionChange = {}
        )
    }
}
