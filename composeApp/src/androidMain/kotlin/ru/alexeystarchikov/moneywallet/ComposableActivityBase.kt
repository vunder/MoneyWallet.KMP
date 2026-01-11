package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

abstract class ComposableActivityBase : FragmentActivity() {
    private val appPrefs: ApplicationPreferenceAccessor by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

//        WindowCompat.enableEdgeToEdge(window)
//        WindowCompat.setDecorFitsSystemWindows(window, false)
        val insetsController = WindowInsetsControllerCompat(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = true
        insetsController.isAppearanceLightNavigationBars = true

        onSettingContent(savedInstanceState)

        val theme: Theme
        val useDynamicColors: Boolean
        runBlocking {
            theme = appPrefs.themeFlow.first()
            useDynamicColors = appPrefs.useDynamicColorFlow.first()
        }

        setContent {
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
                newBase ?: this.applicationContext,
                language
            ) { runBlocking { appPrefs.setLanguage(it) } }
        )
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    protected open fun onSettingContent(savedInstanceState: Bundle?) {}

    @Composable
    protected abstract fun ScreenContent()
}
