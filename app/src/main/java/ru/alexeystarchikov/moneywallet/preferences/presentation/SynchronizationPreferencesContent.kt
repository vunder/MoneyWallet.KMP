package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.AutoSyncPreferenceComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncLicenseComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncNotificationsComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncSigninComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncStatusComponent

@Composable
fun SynchronizationPreferencesContent(
    snackbarHostState: SnackbarHostState,
    viewModel: SynchronizationPreferencesViewModel
) {
    val syncEnabled = viewModel.syncEnabled.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        SyncLicenseComponent(viewModel)

        PrefsDivider()

        SyncSigninComponent(viewModel)

        if (syncEnabled.value) {
            AutoSyncPreferenceComponent(viewModel)

            PrefsDivider()

            SyncStatusComponent(snackbarHostState, viewModel)

            PrefsDivider()

            SyncNotificationsComponent(viewModel)
        }
    }
}
