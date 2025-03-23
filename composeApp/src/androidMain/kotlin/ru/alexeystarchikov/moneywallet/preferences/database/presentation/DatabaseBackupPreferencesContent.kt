package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import android.app.Activity
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import org.koin.compose.getKoin
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.persistentMapOf
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.toImmutableMap
import java.io.File

@Composable
fun DatabaseBackupPreferencesContent() {
    val localContext = LocalContext.current
    val viewModel = koinViewModel<DatabasePreferencesViewModel>()
    val autoBackup = viewModel.autoBackup.collectAsState()
    val autoBackupPeriod = viewModel.autoBackupPeriod.collectAsState()

    var isDialogShown by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    if (isDialogShown) {
        val activity = LocalActivity.current!!
        val preferencesToBackup = getKoin().getAll<PreferenceBackupRestore>()
        val reportEnumerator = getKoin().get<ReportEnumerator>()
        val storageProvider = getKoin().get<CustomReportStorageProvider>()

        BackupDialog(
            onDismiss = { isDialogShown = false },
            onSelect = {
                isDialogShown = false
                coroutineScope.launch {
                    if (it == 0) {
                        backupToCloudStorage(viewModel, activity)
                    } else {
                        backupToOtherApp(
                            activity,
                            viewModel.database,
                            preferencesToBackup,
                            reportEnumerator,
                            storageProvider
                        )
                    }
                }
            }
        )
    }

    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_section_backup),
        icon = { Icon(Icons.Default.CloudUpload, null) }
    ) {
        val authProvider = viewModel.authProvider.collectAsState()
        val signedIn = viewModel.signedIn.collectAsState()
        val activity = LocalActivity.current!!

        LaunchedEffect(Unit) {
            coroutineScope.launch {
                viewModel.initCloudStorage(activity, false)
            }
        }

        BackupProviderComponent(
            value = authProvider,
            onChange = {
                viewModel.setAuthProvider(it)
                coroutineScope.launch {
                    viewModel.initCloudStorage(activity, true)
                }
            },
            signInState = signedIn,
            onSignOut = {
                CoroutineScope(Dispatchers.IO).launch {
                    viewModel.cloudSignOut()
                }
            }
        )

        BackupComponent {
            isDialogShown = true
        }

        val lastFinishedWork = viewModel.lastFinishedWorkFlow.collectAsState(initial = null)
        AutoBackupComponent(
            value = autoBackup,
            lastFinishedWork = lastFinishedWork,
            onChange = {
                viewModel.setAutoBackup(it)
                if (it)
                    BackupWorker.launchPeriodically(
                        localContext,
                        viewModel.autoBackupPeriod.value.days
                    )
                else
                    BackupWorker.cancelPeriodically(localContext)
            }
        )

        AutoBackupPeriodComponent(
            value = autoBackupPeriod,
            enabled = autoBackup,
            onChange = {
                viewModel.setAutoBackupPeriod(it)
                if (viewModel.autoBackup.value)
                    BackupWorker.launchPeriodically(localContext, it.days)
            }
        )
    }
    PrefsDivider()
}

@Composable
fun BackupComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_backup),
        description = stringResource(id = R.string.prefs_backup_description),
        onClick = onClick
    )
}

@Composable
fun BackupDialog(
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.prefs_database_backup_select_target_title)) },
        text = {
            val names = stringArrayResource(id = R.array.prefs_database_backup_target)
            var selectedItem by remember { mutableIntStateOf(-1) }
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = selectedItem == 0,
                            onClick = {
                                selectedItem = 0
                                onSelect(0)
                            },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = false,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        text = names[0]
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = selectedItem == 1,
                            onClick = {
                                selectedItem = 1
                                onSelect(1)
                            },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = false,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        text = names[1]
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
    )
}

@Composable
fun AutoBackupComponent(
    value: State<Boolean>,
    lastFinishedWork: State<String?>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_database_backup_auto_backup),
        description = if (value.value) lastFinishedWork.value else null,
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun BackupProviderComponent(
    value: State<AuthProvider>,
    onChange: (AuthProvider) -> Unit,
    signInState: State<AuthState?>,
    onSignOut: () -> Unit
) {
    val providerValues = AuthProvider.entries.associateWith { it.name }.toImmutableMap()
    Box {
        SettingsSelector(
            name = stringResource(id = R.string.prefs_sync_provider),
            state = value,
            items = providerValues,
            onSave = onChange,
            enabled = signInState.value != AuthState.SigningIn
                    && signInState.value != AuthState.SigningOut
        )

        if (signInState.value == AuthState.SignedIn) {
            TextButton(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(16.dp),
                onClick = onSignOut
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, null)
                Spacer(Modifier.size(4.dp))
                Text(text = stringResource(id = R.string.prefs_sync_sign_out))
            }
        }
    }
}

@Composable
fun AutoBackupPeriodComponent(
    value: State<DaysEnum>,
    enabled: State<Boolean>,
    onChange: (DaysEnum) -> Unit
) {
    val names = stringArrayResource(id = R.array.prefs_database_backup_period_titles)

    SettingsSelector(
        name = stringResource(id = R.string.prefs_database_backup_period),
        description = names[value.value.ordinal],
        state = value,
        enabled = enabled.value,
        items = persistentMapOf(
            DaysEnum.`1day` to names[0],
            DaysEnum.`3days` to names[1],
            DaysEnum.`7days` to names[2]
        ),
        onSave = onChange
    )
}

private suspend fun backupToCloudStorage(
    viewModel: DatabasePreferencesViewModel,
    activity: Activity
) {
    if (viewModel.initCloudStorage(activity)) {
        viewModel.launchDatabaseBackup(activity)
    }
}

private suspend fun backupToOtherApp(
    activity: Activity,
    database: MoneyWalletDatabase,
    preferencesToBackup: List<PreferenceBackupRestore>,
    reportEnumerator: ReportEnumerator,
    storageProvider: CustomReportStorageProvider
) {
    val backupFolder = File(activity.filesDir.path + "/backups")
    if (!backupFolder.exists()) {
        if (!backupFolder.mkdir()) {
            return
        }
    } else {
        val files = backupFolder.listFiles()
        if (files != null) {
            for (file in files) {
                if (!file.delete()) {
                    Log.e("DatabasePreferencesContent", "Not able to delete file " + file.name)
                }
            }
        }
    }
    val filename = LocalDateTime.Format {
        year()
        char('-')
        monthNumber()
        char('-')
        dayOfMonth()
        char('-')
        hour()
        char('-')
        minute()
        char('-')
        second()
    }.format(currentLocalDateTime()) + ".sqlite"
    val outfile = File(backupFolder, filename)
    try {
        val prepared = DatabaseHelper.prepareDatabaseBackup(
            database,
            preferencesToBackup,
            reportEnumerator,
            storageProvider,
            activity,
            outfile,
            performVacuum = true
        )
        if (!prepared) {
            Toast.makeText(
                activity,
                "Error while preparing database backup for other app",
                Toast.LENGTH_LONG
            ).show()
            return
        }
    } catch (e: Exception) {
        CrashesHelper.logError(e, "DatabasePreferenceFragment.backupToOtherApp")
        return
    }
    val uri = FileProvider.getUriForFile(
        activity,
        "${BuildKonfig.APPLICATION_ID}.fileProvider",
        outfile
    )
    val shareIntent = Intent().apply {
        action = Intent.ACTION_SEND
        type = "application/octet-stream"
        putExtra(
            Intent.EXTRA_STREAM,
            uri
        )
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
    }
    val chooser = Intent.createChooser(
        shareIntent,
        activity.getText(R.string.prefs_database_backup_select_target_title)
    )
//    val resInfoList = activity.packageManager
//        .queryIntentActivities(chooser, PackageManager.MATCH_DEFAULT_ONLY)
//    for (resolveInfo in resInfoList) {
//        val packageName = resolveInfo.activityInfo.packageName
//        activity.grantUriPermission(
//            packageName,
//            uri,
//            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
//        )
//    }
    activity.startActivity(chooser)
}

@Preview
@Composable
private fun PreviewBackupDialog() {
    AppTheme {
        BackupDialog({}, {})
    }
}

@Preview
@Composable
private fun PreviewBackupComponent() {
    AppTheme {
        BackupComponent {}
    }
}

@Preview
@Composable
private fun PreviewAutoBackupComponent() {
    AppTheme {
        AutoBackupComponent(
            value = remember { mutableStateOf(true) },
            lastFinishedWork = remember { mutableStateOf("") },
            onChange = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewBackupProviderComponent_Microsoft() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BackupProviderComponent(
            value = remember { mutableStateOf(AuthProvider.Microsoft) },
            onChange = {},
            signInState = remember { mutableStateOf(AuthState.SignedIn) },
            onSignOut = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewBackupProviderComponent_Yandex() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BackupProviderComponent(
            value = remember { mutableStateOf(AuthProvider.Yandex) },
            onChange = {},
            signInState = remember { mutableStateOf(AuthState.SignedIn) },
            onSignOut = {}
        )
    }
}

@Preview
@Composable
private fun PreviewAutoBackupPeriodComponent() {
    AppTheme {
        AutoBackupPeriodComponent(
            value = remember { mutableStateOf(DaysEnum.`7days`) },
            enabled = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}
