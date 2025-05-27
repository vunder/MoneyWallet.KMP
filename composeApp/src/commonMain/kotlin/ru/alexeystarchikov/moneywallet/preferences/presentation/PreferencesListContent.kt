package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_about
import moneywallet.composeapp.generated.resources.prefs_app_analytics
import moneywallet.composeapp.generated.resources.prefs_app_analytics_description
import moneywallet.composeapp.generated.resources.prefs_app_description
import moneywallet.composeapp.generated.resources.prefs_application
import moneywallet.composeapp.generated.resources.prefs_confirmations
import moneywallet.composeapp.generated.resources.prefs_confirmations_description
import moneywallet.composeapp.generated.resources.prefs_database
import moneywallet.composeapp.generated.resources.prefs_database_description
import moneywallet.composeapp.generated.resources.prefs_security
import moneywallet.composeapp.generated.resources.prefs_security_description
import moneywallet.composeapp.generated.resources.prefs_shortcuts
import moneywallet.composeapp.generated.resources.prefs_shortcuts_description
import moneywallet.composeapp.generated.resources.prefs_sync
import moneywallet.composeapp.generated.resources.prefs_sync_summary_changes
import moneywallet.composeapp.generated.resources.prefs_sync_summary_error
import moneywallet.composeapp.generated.resources.prefs_sync_summary_time
import moneywallet.composeapp.generated.resources.prefs_transactions
import moneywallet.composeapp.generated.resources.prefs_transactions_description
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.preferences.PlatformSpecificPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.PreferencePlacementStrategy
import ru.alexeystarchikov.moneywallet.preferences.VisibilityClass
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncStatus
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.TimeService

@Composable
fun PreferencesListContent(
    modifier: Modifier = Modifier,
    syncStatus: SyncStatus?,
    extendedPreferences: Boolean,
    customSections: List<PlatformSpecificPreferenceSection>,
    onScreenClick: (PreferenceScreen) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        PreferenceScreen.all().forEach { item ->
            val customSection = customSections.find { it.placement == item }

            customSection?.let {
                if (it.placementStrategy == PreferencePlacementStrategy.Before) {
                    InsertCustomSection(it, extendedPreferences) {
                        onScreenClick(PreferenceScreen.Custom(it.navigationRoute))
                    }
                }
            }

            when (item) {
                PreferenceScreen.Security -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_security),
                        description = stringResource(Res.string.prefs_security_description),
                        icon = { Icon(Icons.Default.Security, null) }
                    ) {
                        onScreenClick(PreferenceScreen.Security)
                    }
                }

                PreferenceScreen.Application -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_application),
                        description = stringResource(Res.string.prefs_app_description),
                        icon = { Icon(Icons.Default.Settings, null) }
                    ) {
                        onScreenClick(PreferenceScreen.Application)
                    }
                }

                PreferenceScreen.Transactions -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_transactions),
                        description = stringResource(Res.string.prefs_transactions_description),
                        icon = { Icon(Icons.Default.Receipt, null) }
                    ) {
                        onScreenClick(PreferenceScreen.Transactions)
                    }
                }

                PreferenceScreen.Shortcuts -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_shortcuts),
                        description = stringResource(Res.string.prefs_shortcuts_description),
                        icon = { Icon(Icons.Default.Link, null) }
                    ) {
                        onScreenClick(PreferenceScreen.Shortcuts)
                    }
                }

                PreferenceScreen.Confirmations -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_confirmations),
                        description = stringResource(Res.string.prefs_confirmations_description),
                        icon = { Icon(Icons.Default.Check, null) }
                    ) {
                        onScreenClick(PreferenceScreen.Confirmations)
                    }
                }

                PreferenceScreen.Database -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_database),
                        description = stringResource(Res.string.prefs_database_description),
                        icon = { Icon(Icons.Default.DataUsage, null) }
                    ) {
                        onScreenClick(PreferenceScreen.Database)
                    }
                }

                PreferenceScreen.Synchronization -> {
                    val syncSummary = if (syncStatus != null) {
                        val timeService = koinInject<TimeService>()
                        buildString(500) {
                            appendLine(
                                stringResource(
                                    Res.string.prefs_sync_summary_time,
                                    timeService.timeAgo(syncStatus.startTime)
                                ),
                            )
                            if (syncStatus.totalChanges > 0) {
                                appendLine(
                                    stringResource(
                                        Res.string.prefs_sync_summary_changes,
                                        syncStatus.totalChanges
                                    )
                                )
                            } else if (syncStatus.status == Status.Failure) {
                                appendLine(stringResource(Res.string.prefs_sync_summary_error))
                            }
                        }.trim()
                    } else {
                        null
                    }
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_sync),
                        description = syncSummary,
                        icon = { Icon(Icons.Default.Sync, null) }
                    ) {
                        onScreenClick(PreferenceScreen.Synchronization)
                    }
                }

                PreferenceScreen.Analytics -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_app_analytics),
                        description = stringResource(Res.string.prefs_app_analytics_description),
                        icon = { Icon(Icons.Default.BugReport, null) }
                    ) {
                        onScreenClick(PreferenceScreen.Analytics)
                    }
                }

                PreferenceScreen.AppAbout -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_about),
                        description = BuildKonfig.ShortVersion,
                        icon = { Icon(Icons.Outlined.Info, null) }
                    ) {
                        onScreenClick(PreferenceScreen.AppAbout)
                    }
                }

                else -> {}
            }

            customSection?.let {
                if (it.placementStrategy == PreferencePlacementStrategy.After) {
                    InsertCustomSection(it, extendedPreferences) {
                        onScreenClick(PreferenceScreen.Custom(it.navigationRoute))
                    }
                }
            }
        }
    }
}

@Composable
private fun InsertCustomSection(
    section: PlatformSpecificPreferenceSection,
    extendedPreferences: Boolean,
    onClick: () -> Unit
) {
    if (section.visibilityClass == VisibilityClass.Regular || extendedPreferences) {
        SettingsClickable(
            name = section.title(),
            description = section.description(),
            icon = { section.icon() },
            onClick = onClick
        )
    }
}

@Preview
@Composable
private fun PreviewPreferencesListContent() {
    AppTheme {
        PreferencesListContent(
            syncStatus = null,
            extendedPreferences = true,
            customSections = emptyList(),
            onScreenClick = {}
        )
    }
}
