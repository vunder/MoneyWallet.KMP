package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.write
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import me.kosert.flowbus.GlobalBus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_cloud_upload_24
import moneywallet.composeapp.generated.resources.baseline_login_24
import moneywallet.composeapp.generated.resources.baseline_logout_24
import moneywallet.composeapp.generated.resources.prefs_backup
import moneywallet.composeapp.generated.resources.prefs_backup_description
import moneywallet.composeapp.generated.resources.prefs_backup_last_date
import moneywallet.composeapp.generated.resources.prefs_database_backup_auto_backup
import moneywallet.composeapp.generated.resources.prefs_database_backup_period
import moneywallet.composeapp.generated.resources.prefs_database_backup_period_titles
import moneywallet.composeapp.generated.resources.prefs_database_backup_select_target_title
import moneywallet.composeapp.generated.resources.prefs_database_backup_target
import moneywallet.composeapp.generated.resources.prefs_database_section_backup
import moneywallet.composeapp.generated.resources.prefs_sync_provider
import moneywallet.composeapp.generated.resources.prefs_sync_sign_in
import moneywallet.composeapp.generated.resources.prefs_sync_sign_out
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.nameWithoutExtension
import ru.alexeystarchikov.moneywallet.helpers.new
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
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.toImmutableMap
import kotlin.uuid.Uuid

@Composable
fun DatabaseBackupPreferencesContent() {
    val viewModel = koinViewModel<DatabasePreferencesViewModel>()
    val autoBackup = viewModel.autoBackup.collectAsState()
    val autoBackupPeriod = viewModel.autoBackupPeriod.collectAsState()

    var isDialogShown by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    if (isDialogShown) {
        val preferencesToBackup = getKoin().getAll<PreferenceBackupRestore>()
        val reportEnumerator = getKoin().get<ReportEnumerator>()
        val storageProvider = getKoin().get<CustomReportStorageProvider>()
        val fileManager = koinInject<FileManager>()
        val syncPreferences = koinInject<SynchronizationPreferenceAccessor>()
        val databasePreferences = koinInject<DatabasePreferenceAccessor>()
        val timeService = koinInject<TimeService>()
        val crashLogger = koinInject<CrashLogger>()
        val snackbar = LocalSnackbarHostState.current

        BackupDialog(
            onDismiss = { isDialogShown = false },
            onSelect = {
                isDialogShown = false
                CoroutineScope(Dispatchers.IO).launch {
                    if (it == 0) {
                        backupToCloudStorage(viewModel)
                    } else {
                        backupToOtherApp(
                            database = viewModel.database,
                            preferencesToBackup = preferencesToBackup,
                            reportEnumerator = reportEnumerator,
                            storageProvider = storageProvider,
                            fileManager = fileManager,
                            syncEnabled = syncPreferences.syncEnabledFlow.first(),
                            databasePreferenceAccessor = databasePreferences,
                            timeService = timeService,
                            crashLogger = crashLogger
                        ) { error ->
                            coroutineScope.launch {
                                snackbar.showSnackbar(
                                    message = error,
                                    duration = SnackbarDuration.Short,
                                    withDismissAction = true
                                )
                            }
                        }
                    }
                }
            }
        )
    }

    SettingsGroup(
        name = stringResource(Res.string.prefs_database_section_backup),
        icon = { Icon(painterResource(Res.drawable.baseline_cloud_upload_24), null) }
    ) {
        val authProvider = viewModel.authProvider.collectAsState()
        val signedIn = viewModel.signedIn.collectAsState()

        LaunchedEffect(Unit) {
            CoroutineScope(Dispatchers.IO).launch {
                viewModel.initCloudStorage(false)
            }
        }

        BackupProviderComponent(
            value = authProvider,
            onChange = {
                coroutineScope.launch {
                    viewModel.setAuthProvider(it).join()
                    viewModel.initCloudStorage(true)
                }
            },
            signInState = signedIn,
            onSignIn = {
                CoroutineScope(Dispatchers.IO).launch {
                    viewModel.initCloudStorage()
                }
            },
            onSignOut = {
                CoroutineScope(Dispatchers.IO).launch {
                    viewModel.cloudSignOut()
                }
            }
        )

        val lastBackupDate by viewModel.lastBackupDateFlow.collectAsState(initial = null)
        BackupComponent(
            lastBackupDate = lastBackupDate,
            onClick = { isDialogShown = true }
        )

        AutoBackupComponent(
            value = autoBackup,
            onChange = viewModel::setAutoBackup
        )

        AutoBackupPeriodComponent(
            value = autoBackupPeriod,
            enabled = autoBackup,
            onChange = viewModel::setAutoBackupPeriod
        )
    }
    PrefsDivider()
}

@Composable
fun BackupComponent(
    lastBackupDate: String?,
    onClick: () -> Unit
) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_backup),
        description = listOfNotNull(
            stringResource(Res.string.prefs_backup_description),
            lastBackupDate?.let { stringResource(Res.string.prefs_backup_last_date, it) }
        ).joinToString("\n"),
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
        title = { Text(text = stringResource(Res.string.prefs_database_backup_select_target_title)) },
        text = {
            val names = stringArrayResource(Res.array.prefs_database_backup_target)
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
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_database_backup_auto_backup),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun BackupProviderComponent(
    value: State<CloudStorageAuthProvider>,
    onChange: (CloudStorageAuthProvider) -> Unit,
    signInState: State<AuthState?>,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val providerValues = CloudStorageAuthProvider.entries.associateWith { it.name }.toImmutableMap()
    Box {
        SettingsSelector(
            name = stringResource(Res.string.prefs_sync_provider),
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
                Icon(painterResource(Res.drawable.baseline_logout_24), null)
                Spacer(Modifier.size(4.dp))
                Text(text = stringResource(Res.string.prefs_sync_sign_out))
            }
        } else if (signInState.value == AuthState.NeedToSignIn || signInState.value == AuthState.SignedOut) {
            TextButton(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(16.dp),
                onClick = onSignIn
            ) {
                Icon(painterResource(Res.drawable.baseline_login_24), null)
                Spacer(Modifier.size(4.dp))
                Text(text = stringResource(Res.string.prefs_sync_sign_in))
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
    val names = stringArrayResource(Res.array.prefs_database_backup_period_titles)

    SettingsSelector(
        name = stringResource(Res.string.prefs_database_backup_period),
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

private suspend fun backupToCloudStorage(viewModel: DatabasePreferencesViewModel) {
    if (viewModel.initCloudStorage()) {
        viewModel.launchDatabaseBackup()
    }
}

private suspend fun backupToOtherApp(
    database: IMoneyWalletDatabase,
    preferencesToBackup: List<PreferenceBackupRestore>,
    reportEnumerator: ReportEnumerator,
    storageProvider: CustomReportStorageProvider,
    fileManager: FileManager,
    syncEnabled: Boolean,
    databasePreferenceAccessor: DatabasePreferenceAccessor,
    timeService: TimeService,
    crashLogger: CrashLogger,
    onError: (String) -> Unit
) {
    val backupFolder = fileManager.getBackupsFolder()
    try {
        SystemFileSystem.createDirectories(backupFolder)
    } catch (_: Throwable) {
    }

    try {
        val files = fileManager.listFiles(backupFolder.toString())
        for (file in files) {
            SystemFileSystem.delete(Path(backupFolder, file), false)
        }
    } catch (_: Throwable) {
    }

    val filename = LocalDateTime.Format {
        year()
        char('-')
        monthNumber()
        char('-')
        day()
        char('-')
        hour()
        char('-')
        minute()
        char('-')
        second()
    }.format(currentLocalDateTime()) + ".sqlite"
    val outfile = Path(backupFolder, filename)
    val databaseFullPath = fileManager.getDatabasePath("moneywallet.sqlite")
    try {
        val prepared = DatabaseHelper.prepareDatabaseBackup(
            database,
            preferencesToBackup,
            reportEnumerator,
            storageProvider,
            databaseFullPath,
            fileManager.getDatabasePath("dbBackup_${Uuid.new()}.sqlite"),
            outfile,
            syncEnabled = syncEnabled,
            crashLogger = crashLogger,
            performVacuum = true
        )
        if (!prepared) {
            onError("Error while preparing database backup for other app")
            return
        }
    } catch (e: Exception) {
        crashLogger.logError(e, "DatabasePreferenceFragment.backupToOtherApp")
        onError(e.message ?: e.toString())
        return
    }

    val file = FileKit.openFileSaver(
        suggestedName = outfile.nameWithoutExtension,
        defaultExtension = "sqlite",
        dialogSettings = FileKitDialogSettings.createDefault()
    )
    try {
        file?.write(PlatformFile(outfile))
        if (file != null)
            databasePreferenceAccessor.setLastBackupDate(timeService.getLocalDateTime())
        SystemFileSystem.delete(outfile)
    } catch (ex: Throwable) {
        GlobalBus.post(
            ToastMessageEvent(
                "Error saving backup\n" + (ex.message ?: ""),
                ToastMessageEvent.ToastDurationType.SHORT
            )
        )
        crashLogger.logError(ex, "DatabaseBackupPreferencesContent.backupToOtherApp")
    }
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
        BackupComponent(lastBackupDate = "02 Dec 2026 10:20:30", onClick = {})
    }
}

@Preview
@Composable
private fun PreviewAutoBackupComponent() {
    AppTheme {
        AutoBackupComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewBackupProviderComponent_SignIn1() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BackupProviderComponent(
            value = remember { mutableStateOf(CloudStorageAuthProvider.Microsoft) },
            onChange = {},
            signInState = remember { mutableStateOf(AuthState.SignedOut) },
            onSignIn = {},
            onSignOut = {}
        )
    }
}

@Preview
@Composable
private fun PreviewBackupProviderComponent_SignIn2() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BackupProviderComponent(
            value = remember { mutableStateOf(CloudStorageAuthProvider.Microsoft) },
            onChange = {},
            signInState = remember { mutableStateOf(AuthState.NeedToSignIn) },
            onSignIn = {},
            onSignOut = {}
        )
    }
}

@Preview
@Composable
private fun PreviewBackupProviderComponent_Microsoft() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BackupProviderComponent(
            value = remember { mutableStateOf(CloudStorageAuthProvider.Microsoft) },
            onChange = {},
            signInState = remember { mutableStateOf(AuthState.SignedIn) },
            onSignIn = {},
            onSignOut = {}
        )
    }
}

@Preview
@Composable
private fun PreviewBackupProviderComponent_Yandex() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BackupProviderComponent(
            value = remember { mutableStateOf(CloudStorageAuthProvider.Yandex) },
            onChange = {},
            signInState = remember { mutableStateOf(AuthState.SignedIn) },
            onSignIn = {},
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
