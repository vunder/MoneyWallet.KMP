package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.collections.immutable.persistentMapOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.application.DaysEnum
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatabasePreferencesContent() {
    val viewModel = hiltViewModel<DatabasePreferencesViewModel>()
    val autoBackup = viewModel.autoBackup.collectAsState()
    val autoBackupPeriod = viewModel.autoBackupPeriod.collectAsState()

    var isDialogShown by remember { mutableStateOf(false) }
    if (isDialogShown) {
        BackupDialog(
            onDismiss = { isDialogShown = false },
            onSelect = {
                isDialogShown = false
//                    if (it == 0) {
//                        backupToOneDrive()
//                    } else {
//                        backupToOtherApp()
//                    }
            })
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroup(
            name = stringResource(id = R.string.prefs_database_section_backup),
            icon = { Icon(painterResource(id = R.drawable.ic_backup_black_24dp), null) }
        ) {
            BackupComponent {
                isDialogShown = true
            }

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
    }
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
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = false,
                            onClick = { onSelect(0) },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 4.dp),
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
                            selected = false,
                            onClick = { onSelect(1) },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 4.dp),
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
fun BackupComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_backup),
        description = stringResource(id = R.string.prefs_backup_description),
        onClick = onClick
    )
}

@Composable
fun AutoBackupComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_database_backup_auto_backup),
        state = value,
        onClick = { onChange(!value.value) }
    )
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
            onChange = {}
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
