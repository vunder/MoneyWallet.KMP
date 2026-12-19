package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.application.AccountWidgetViewModel
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.AccountPicker
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

class AccountWidgetConfigureActivity : AppCompatActivity() {
    private val appPrefs: ApplicationPreferenceAccessor by inject()

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val theme: Theme
        val useDynamicColors: Boolean
        runBlocking {
            theme = appPrefs.themeFlow.first()
            useDynamicColors = appPrefs.useDynamicColorFlow.first()
        }

        setContent {
            AppTheme(AppThemeHelper.isDarkTheme(theme), useDynamicColors) {
                Content()
            }
        }
    }

    @Composable
    private fun Content() {
        val viewModel = koinViewModel<AccountWidgetViewModel>()
        val accounts by viewModel.accounts.collectAsState(initial = persistentListOf())
        val coroutineScope = rememberCoroutineScope()
        var isSaving by remember { mutableStateOf(false) }

        Scaffold(
            // Same as the picker, it may not fill the whole screen
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.widget_account_title)) },
                    colors = topAppBarColorsDefault(),
                    scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
                )
            }
        ) { contentPadding ->
            Box(modifier = Modifier.padding(contentPadding)) {
                AccountPicker(
                    accounts = accounts,
                    onSelect = { id ->
                        // Ignore further taps, another account could be saved over the first one
                        if (!isSaving) {
                            isSaving = true
                            coroutineScope.launch {
                                viewModel.getAccountWithCurrency(id)
                                    ?.let { (account, currency) -> saveAndFinish(account, currency) }
                                    ?: run { isSaving = false }
                            }
                        }
                    }
                )
            }
        }
    }

    private suspend fun saveAndFinish(account: Account, currency: Currency) {
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)
        updateAppWidgetState(this, glanceId) { it.saveAccount(account, currency) }
        AccountWidget().update(this, glanceId)

        val resultValue = Intent()
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_OK, resultValue)
        finish()
    }
}
