package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.application.AndroidThemeDetector
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

abstract class ComposableActivityBase : FragmentActivity() {
    private val appPrefs: ApplicationPreferenceAccessor by inject()
    private val crashLogger: CrashLogger by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Finished before creation (e.g. relaunched in a new task): don't set up the content
        if (isFinishing) return

//        WindowCompat.enableEdgeToEdge(window)
//        WindowCompat.setDecorFitsSystemWindows(window, false)
        AndroidThemeDetector.setIsDark(this.resources.configuration.uiMode == Configuration.UI_MODE_NIGHT_YES)

        onSettingContent(savedInstanceState)

        setContent {
            val appPrefs = koinInject<ApplicationPreferenceAccessor>()
            val theme by appPrefs.themeFlow.collectAsState(initial = Theme.System)
            val useDynamicColors by appPrefs.useDynamicColorFlow.collectAsState(initial = false)
            AppTheme(AppThemeHelper.isDarkTheme(theme), useDynamicColors) {
                ScreenContent()
            }
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { view, insets ->
                val bottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                view.updatePadding(bottom = bottom)
                insets
            }
        }
    }

    override fun attachBaseContext(newBase: Context?) {
        val language = runBlocking { appPrefs.languageFlow.first() }
        super.attachBaseContext(
            AppLanguageHelper.changeLanguage(
                context = newBase ?: this.applicationContext,
                lang = language,
                onLanguageChange = { runBlocking { appPrefs.setLanguage(it) } },
                crashLogger = crashLogger
            )
        )
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AndroidThemeDetector.setIsDark(newConfig.uiMode == Configuration.UI_MODE_NIGHT_YES)
    }

    protected open fun onSettingContent(savedInstanceState: Bundle?) {}

    @Composable
    protected abstract fun ScreenContent()
}
