package ru.alexeystarchikov.moneywallet.helpers

import android.annotation.TargetApi
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.util.Log
import androidx.preference.PreferenceManager
import java.util.*

object AppLanguageHelper {
    @JvmStatic
    fun changeLanguage(context: Context) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        var language = preferences.getString("app_language", "System")
        Log.d("AppLanguageHelper", "Prefs language is $language")
        if (language != "System") {
            if (language == "Default") {
                preferences.edit().putString("app_language", "System").apply()
                return
            }
            if (language?.length == 2) {
                language = when (language) {
                    "ru" -> {
                        "ru-RU"
                    }
                    "en" -> {
                        "en-US"
                    }
                    else -> {
                        "System"
                    }
                }
                preferences.edit().putString("app_language", language).apply()
                return
            }

            if (language == "System" || language.isNullOrBlank())
                return

            try {
                Log.d("AppLanguageHelper", "Set locale from $language")
                setLocale(context, language.substring(0, 2)) //truncating language to first two chart to get
                // language only, without region information
            } catch (exception: Exception) {
                val props = hashMapOf("Lang" to language)
                CrashesHelper.logError(exception, "AppLanguageHelper.changeLanguage", props)
            }
        }
    }

    private fun setLocale(context: Context, language: String) {
        Log.d("AppLanguageHelper", "trying to set locale to $language")
        // updating the language for devices above android nougat
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            updateResources(context, language)
        }
        // for devices having lower version of android os
        updateResourcesLegacy(context, language)
    }

    // the method is used update the language of application by creating
    // object of inbuilt Locale class and passing language argument to it
    @TargetApi(Build.VERSION_CODES.N)
    private fun updateResources(context: Context, language: String) {
        val locale = Locale(language)
        Locale.setDefault(locale)

        val configuration = context.resources.configuration
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)

        context.createConfigurationContext(configuration)
    }

    @Suppress("DEPRECATION")
    private fun updateResourcesLegacy(context: Context, language: String) {
        val locale = Locale(language)
        Locale.setDefault(locale)
        val resources: Resources = context.resources
        val configuration: Configuration = resources.configuration
        configuration.locale = locale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            configuration.setLayoutDirection(locale)
        }
        resources.updateConfiguration(configuration, resources.displayMetrics)
    }
}
