package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_bug_report_24
import moneywallet.composeapp.generated.resources.baseline_check_24
import moneywallet.composeapp.generated.resources.baseline_data_usage_24
import moneywallet.composeapp.generated.resources.baseline_info_outlined_24
import moneywallet.composeapp.generated.resources.baseline_receipt_24
import moneywallet.composeapp.generated.resources.baseline_security_24
import moneywallet.composeapp.generated.resources.baseline_settings_24
import moneywallet.composeapp.generated.resources.baseline_sync_24
import moneywallet.composeapp.generated.resources.prefs_about
import moneywallet.composeapp.generated.resources.prefs_analytics
import moneywallet.composeapp.generated.resources.prefs_analytics_description
import moneywallet.composeapp.generated.resources.prefs_app_description
import moneywallet.composeapp.generated.resources.prefs_application
import moneywallet.composeapp.generated.resources.prefs_confirmations
import moneywallet.composeapp.generated.resources.prefs_confirmations_description
import moneywallet.composeapp.generated.resources.prefs_database
import moneywallet.composeapp.generated.resources.prefs_database_description
import moneywallet.composeapp.generated.resources.prefs_security
import moneywallet.composeapp.generated.resources.prefs_security_description
import moneywallet.composeapp.generated.resources.prefs_sync
import moneywallet.composeapp.generated.resources.prefs_sync_summary_changes
import moneywallet.composeapp.generated.resources.prefs_sync_summary_error
import moneywallet.composeapp.generated.resources.prefs_sync_summary_time
import moneywallet.composeapp.generated.resources.prefs_transactions
import moneywallet.composeapp.generated.resources.prefs_transactions_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.persistentListOf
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
    customSections: ImmutableList<PlatformSpecificPreferenceSection>,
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
                        onScreenClick(PreferenceScreen.Custom(it.name))
                    }
                }
            }

            when (item) {
                PreferenceScreen.Security -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_security),
                        description = stringResource(Res.string.prefs_security_description),
                        icon = { Icon(painterResource(Res.drawable.baseline_security_24), null) },
                        nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Security)
                    ) {
                        onScreenClick(PreferenceScreen.Security)
                    }
                }

                PreferenceScreen.Application -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_application),
                        description = stringResource(Res.string.prefs_app_description),
                        icon = { Icon(painterResource(Res.drawable.baseline_settings_24), null) },
                        nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Application)
                    ) {
                        onScreenClick(PreferenceScreen.Application)
                    }
                }

                PreferenceScreen.Transactions -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_transactions),
                        description = stringResource(Res.string.prefs_transactions_description),
                        icon = { Icon(painterResource(Res.drawable.baseline_receipt_24), null) },
                        nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Transactions)
                    ) {
                        onScreenClick(PreferenceScreen.Transactions)
                    }
                }

                PreferenceScreen.Confirmations -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_confirmations),
                        description = stringResource(Res.string.prefs_confirmations_description),
                        icon = { Icon(painterResource(Res.drawable.baseline_check_24), null) },
                        nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Confirmations)
                    ) {
                        onScreenClick(PreferenceScreen.Confirmations)
                    }
                }

                PreferenceScreen.Database -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_database),
                        description = stringResource(Res.string.prefs_database_description),
                        icon = { Icon(painterResource(Res.drawable.baseline_data_usage_24), null) },
                        nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Database)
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
                        icon = { Icon(painterResource(Res.drawable.baseline_sync_24), null) },
                        nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Synchronization)
                    ) {
                        onScreenClick(PreferenceScreen.Synchronization)
                    }
                }

                PreferenceScreen.Analytics -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_analytics),
                        description = stringResource(Res.string.prefs_analytics_description),
                        icon = { Icon(painterResource(Res.drawable.baseline_bug_report_24), null) },
                        nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Analytics)
                    ) {
                        onScreenClick(PreferenceScreen.Analytics)
                    }
                }

                PreferenceScreen.AppAbout -> {
                    SettingsClickable(
                        name = stringResource(Res.string.prefs_about),
                        description = BuildKonfig.ShortVersion,
                        icon = {
                            Icon(
                                painterResource(Res.drawable.baseline_info_outlined_24),
                                null
                            )
                        },
                        nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.AppAbout)
                    ) {
                        onScreenClick(PreferenceScreen.AppAbout)
                    }
                }

                else -> {}
            }

            customSection?.let {
                if (it.placementStrategy == PreferencePlacementStrategy.After) {
                    InsertCustomSection(it, extendedPreferences) {
                        onScreenClick(PreferenceScreen.Custom(it.name))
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
    val isVisible = when (section.visibilityClass) {
        VisibilityClass.Extended -> extendedPreferences
        VisibilityClass.Custom -> section.isVisible()
        else -> true
    }
    if (isVisible) {
        SettingsClickable(
            name = section.title(),
            description = section.description(),
            icon = { section.icon() },
            nameModifier = Modifier.sharedPreferenceTitle(PreferenceScreen.Custom(section.name)),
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
            customSections = persistentListOf(),
            onScreenClick = {}
        )
    }
}
