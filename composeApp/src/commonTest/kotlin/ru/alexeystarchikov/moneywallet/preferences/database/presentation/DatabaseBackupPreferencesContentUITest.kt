package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_backup_description
import moneywallet.composeapp.generated.resources.prefs_backup_last_date
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class DatabaseBackupPreferencesContentUITest {
    @Test
    fun backupRowShowsLastBackupDate() = runComposeUiTest {
        var label = ""
        var description = ""
        setContent {
            label = stringResource(Res.string.prefs_backup_last_date, "02 Dec 2026 10:20:30")
            description = stringResource(Res.string.prefs_backup_description)
            BackupComponent(lastBackupDate = "02 Dec 2026 10:20:30", onClick = {})
        }

        onNodeWithText(label, substring = true).assertIsDisplayed()
        onNodeWithText(description, substring = true).assertIsDisplayed()
    }

    @Test
    fun backupRowShowsOnlyDescriptionWithoutBackup() = runComposeUiTest {
        var description = ""
        setContent {
            description = stringResource(Res.string.prefs_backup_description)
            BackupComponent(lastBackupDate = null, onClick = {})
        }

        onNodeWithText(description).assertIsDisplayed()
    }
}
