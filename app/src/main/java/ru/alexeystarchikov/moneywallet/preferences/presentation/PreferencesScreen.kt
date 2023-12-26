package ru.alexeystarchikov.moneywallet.preferences.presentation

import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutContent
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.preferences.ShortcutsActivity
import ru.alexeystarchikov.moneywallet.preferences.application.PreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesScreen(onNavigateBack: () -> Unit) {
    val snackbarHostState = remember { SnackbarHostState() }
    val viewModel = hiltViewModel<PreferencesViewModel>()
    val showNotifications by viewModel.showNotificationPreferences.collectAsState()
    val syncViewModel = hiltViewModel<SynchronizationPreferencesViewModel>()
    val syncStatus by syncViewModel.latestStatusFlow.collectAsState(initial = null)

    val purchased = PreferencesHelper.proVersionStatus(LocalContext.current)
    val showPurchase = purchased != PurchaseStatus.Purchased

    val selectedScreen by viewModel.screen.collectAsState()

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Text(
                        text = stringResource(
                            id = when (selectedScreen) {
                                PreferenceScreen.Shortcuts,
                                null -> R.string.prefs_activity_title

                                PreferenceScreen.Security -> R.string.prefs_security
                                PreferenceScreen.Application -> R.string.prefs_application
                                PreferenceScreen.Transactions -> R.string.prefs_transactions
//                                PreferenceScreen.Shortcuts -> R.string.prefs_shortcuts
                                PreferenceScreen.Confirmations -> R.string.prefs_confirmations
                                PreferenceScreen.Database -> R.string.prefs_database
                                PreferenceScreen.Synchronization -> R.string.prefs_sync
                                PreferenceScreen.SharedData -> R.string.prefs_shared_data
                                PreferenceScreen.Notifications -> R.string.prefs_notifications
                                PreferenceScreen.Analytics -> R.string.prefs_app_analytics
                                PreferenceScreen.AppAbout -> R.string.prefs_about
                                PreferenceScreen.Purchase -> R.string.prefs_purchase
//                                else -> R.string.prefs_activity_title
                            }
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        if (selectedScreen != null) {
                            viewModel.setActiveScreen(null)
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPaddings ->
        val coroutineScope = rememberCoroutineScope()

        Surface(modifier = Modifier.padding(innerPaddings)) {
            if (selectedScreen == PreferenceScreen.Shortcuts) {
                val localContext = LocalContext.current
                localContext.startActivity(Intent(localContext, ShortcutsActivity::class.java))
            }
            when (selectedScreen) {
                PreferenceScreen.Security -> SecurityPreferencesContent()
                PreferenceScreen.Application -> ApplicationPreferencesContent()
                PreferenceScreen.Transactions -> TransactionsPreferencesContent()
//                PreferenceScreen.Shortcuts -> ShortcutsPreferencesContent()
                PreferenceScreen.Confirmations -> ConfirmationsPreferencesContent()
                PreferenceScreen.Database -> DatabasePreferencesContent(snackbarHostState)
                PreferenceScreen.Synchronization -> SynchronizationPreferencesContent(
                    snackbarHostState,
                    syncViewModel,
                    onGoBack = onNavigateBack
                )
//                PreferenceScreen.SharedData -> ConfirmationsPreferencesContent()
                PreferenceScreen.Notifications -> NotificationsPreferencesContent()
                PreferenceScreen.Analytics -> AnalyticsContent()
                PreferenceScreen.AppAbout -> AppAboutContent()

                else -> PreferenceGroups(
                    syncStatus = syncStatus,
                    showNotifications = showNotifications,
                    showPurchase = showPurchase,
                    onScreenClick = {
                        coroutineScope.launch {
                            delay(300)
                            viewModel.setActiveScreen(it)
                        }
                    }
                )
            }
        }
    }
}
