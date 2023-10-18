package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import kotlin.math.max
import kotlin.math.min

@Composable
fun getReportTagsSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val tags = configuration.tags
    return if (tags == null) {
        stringResource(
            if (configuration.withoutTags()) R.string.report_settings_tags_with_or_without else R.string.report_settings_tags_with_any_tag_only
        )
    } else {
        val tagNames = ArrayList<String>()
        val withoutTags = configuration.withoutTags()
        if (withoutTags) {
            tagNames.add(stringResource(R.string.report_settings_tags_without_tags_state))
        }
        tagNames.addAll(tags.mapNotNull { database.tagDao[it]?.name })
        var idx =
            min(3, tagNames.size - if (withoutTags && tags.isNotEmpty()) 1 else 0)
        idx = max(0, idx)
        var value = tagNames.subList(0, idx).joinToString(", ")
        if (tags.size > min(if (withoutTags) 2 else 3, tags.size)) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneTagSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val tags = configuration.tags
    return if (tags == null) {
        stringResource(R.string.report_settings_tags_all_tags)
    } else {
        val tagNames = java.util.ArrayList<String>()
        tagNames.addAll(tags.mapNotNull { database.tagDao[it]?.name })
        val idx = min(3, tagNames.size)
        var value = tagNames.subList(0, idx).joinToString(", ")
        if (tags.size > min(3, tags.size)) {
            value += ", ..."
        }
        value
    }
}
