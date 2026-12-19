package ru.alexeystarchikov.moneywallet.appAbout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_app_web_site_fb
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.getCurrentStore

class AppAboutViewModel(
    private val appServices: AppServices,
    private val platform: Platform
) : ViewModel() {
    val storeName
        get() = getCurrentStore()

    fun sendEmail() {
        val subject = "#MoneyWallet ${BuildKonfig.VERSION_NAME} support request"
        val body = buildString(500) {
            append("App ").append(BuildKonfig.VERSION_NAME).append(" Code ")
                .appendLine(BuildKonfig.VERSION_CODE)
            appendLine(platform.name)
            if (platform.deviceName.isNotBlank()) appendLine(platform.deviceName)
            appendLine("Platform ${platform.platform} ")
            append("Flavor=").appendLine(getCurrentStore())
            append("DB_VERSION=").appendLine(DB_VERSION)
            append("Country=").appendLine(platform.country)
            append("Language=").appendLine(platform.language)
//                database.openHelper.readableDatabase.query("SELECT Date, VersionMajor, VersionMinor, AndroidVersion  FROM Version ORDER BY VersionMajor DESC, VersionMinor DESC, AndroidVersion DESC")
//                    .use { cursor ->
//                        if (cursor.moveToNext()) {
//                                append("Last DB update: ")
//                                append("Date=").append(cursor.getString(0)).append(", ")
//                                append("VersionMajor=").append(cursor.getInt(1)).append(", ")
//                                append("VersionMinor=").append(cursor.getInt(2)).append(", ")
//                                append("AndroidVersion=").appendLine(cursor.getInt(3))
//                        }
//                    }
        }

        appServices.launchEmail("support@money-wallet.net", subject, body)
    }

    fun sendIconAuthorEmail() {
        appServices.launchEmail("spider3220@outlook.com")
    }

    fun openVkPage() {
        appServices.openUrl("http://vk.com/MoneyWallet")
    }

    fun openUserGuide() {
        appServices.openUrl(userGuideUrl(platform.language))
    }

    fun openFbPage() = viewModelScope.launch(Dispatchers.IO) {
        appServices.openUrl(getString(Res.string.prefs_app_web_site_fb))
    }
}

private fun userGuideUrl(language: String) =
    "https://money-wallet.net/${if (language.equals("ru", true)) "ru" else "en"}/help/"
