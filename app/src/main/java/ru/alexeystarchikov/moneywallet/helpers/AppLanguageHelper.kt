package ru.alexeystarchikov.moneywallet.helpers

import android.annotation.TargetApi
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.preference.PreferenceManager
import java.util.*

object AppLanguageHelper {
    @JvmStatic
    fun changeLanguage(context: Context): Context {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        var language = preferences.getString("app_language", "System")
        Log.d("AppLanguageHelper", "Prefs language is $language")
        if (language != "System") {
            if (language == "Default") {
                preferences.edit().putString("app_language", "System").apply()
                return context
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
                return context
            }

            if (language == "System" || language.isNullOrBlank())
                return context

            try {
                Log.d("AppLanguageHelper", "Set locale from $language")
                //truncating language to first two chart to get language only, without region information
                return setLocale(context, language)
            } catch (exception: Exception) {
                val props = hashMapOf("Lang" to language)
                CrashesHelper.logError(exception, "AppLanguageHelper.changeLanguage", props)
            }
        }
        return context
    }

    private fun setLocale(context: Context, language: String): Context {
        val tag = Locale.getDefault().toLanguageTag()
        val newLocaleCode = if (tag.contains('-'))
            language.substringBefore('-') + "-" + tag.substringAfter('-')
        else
            language.substringBefore('-') + "-" + tag.uppercase()
        Log.d("AppLanguageHelper", "trying to set locale to $language with $newLocaleCode")

        val locale =
            Locale.getAvailableLocales().firstOrNull { it.toLanguageTag() == newLocaleCode }
                ?.let {
                    Log.d("AppLanguageHelper", "selected locale for $newLocaleCode: $it")
                    it
                } ?: run {
                Locale.getAvailableLocales().firstOrNull { it.toLanguageTag() == language }
            } ?: run {
                val defLocale = Locale(language)
                Log.d(
                    "AppLanguageHelper",
                    "did not found locale for $newLocaleCode, creating new: $defLocale"
                )
                defLocale
            }
        Locale.setDefault(locale)

        // updating the language for devices above android nougat
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            return updateApplicationLocations(context, locale)

        // updating the language for devices above android nougat
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.N)
            return updateResources(context, locale)

        // for devices having lower version of android os
        return updateResourcesLegacy(context, locale)
    }

    @TargetApi(Build.VERSION_CODES.TIRAMISU)
    private fun updateApplicationLocations(context: Context, locale: Locale): Context {
        val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(locale.toLanguageTag())
        // Call this on the main thread as it may require Activity.restart()
        AppCompatDelegate.setApplicationLocales(appLocale)
        return context
    }

    // the method is used update the language of application by creating
// object of inbuilt Locale class and passing language argument to it
    @TargetApi(Build.VERSION_CODES.N_MR1)
    private fun updateResources(context: Context, locale: Locale): Context {
        val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(locale.toLanguageTag())
        // Call this on the main thread as it may require Activity.restart()
        AppCompatDelegate.setApplicationLocales(appLocale)

        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }

    @Suppress("DEPRECATION")
    private fun updateResourcesLegacy(context: Context, locale: Locale): Context {
        val resources: Resources = context.resources
        val configuration: Configuration = resources.configuration
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            configuration.setLocale(locale)
            configuration.setLayoutDirection(locale)
        } else {
            configuration.locale = locale
        }
        resources.updateConfiguration(configuration, resources.displayMetrics)
        return context
    }
}
