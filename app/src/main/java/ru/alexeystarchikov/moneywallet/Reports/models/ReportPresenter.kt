package ru.alexeystarchikov.moneywallet.Reports.models

import android.os.Bundle
import androidx.core.os.bundleOf
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel

data class ReportPresenter(
    val reportType: Class<out CustomReportViewModel>,
    val name: String,
    val description: String? = null,
    val configName: String? = null
) {
    fun serialize() =
        bundleOf(
            "type" to reportType.name,
            "name" to name,
            "description" to description,
            "config" to configName
        )

    companion object {
        fun Bundle.deserialize(): ReportPresenter =
            ReportPresenter(
                Class.forName(getString("type") ?: "")
                    .asSubclass(CustomReportViewModel::class.java),
                getString("name") ?: "",
                getString("description"),
                getString("config")
            )
    }
}

val EmptyReportPresenter = ReportPresenter(CustomReportViewModel::class.java, "")
