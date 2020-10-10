package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.res.Configuration
import androidx.preference.PreferenceManager
import java.util.*

object AppLanguageHelper {
    @JvmStatic
    fun changeLanguage(context: Context) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        var language = preferences.getString("app_language", "System")
        if (language != "System") {
            if (language == "Default") {
                preferences.edit().putString("app_language", "System").apply()
                return
            }
            if (language!!.length == 2) {
                language = if (language == "ru") {
                    "ru-RU"
                } else if (language == "en") {
                    "en-US"
                } else {
                    "System"
                }
                preferences.edit().putString("app_language", language).apply()
                return
            }
            val myLocale = Locale(language.substring(0, 2)) //truncating language to first two chart to get
            // language only, without region information
            Locale.setDefault(myLocale)
            val config = Configuration()
            config.locale = myLocale
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
        }
    }
}