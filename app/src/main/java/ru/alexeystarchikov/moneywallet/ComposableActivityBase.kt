package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.application.ScreenLogger
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import javax.inject.Inject

@AndroidEntryPoint
abstract class ComposableActivityBase : FragmentActivity() {
    @Inject
    lateinit var screenLogger: ScreenLogger

    @Inject
    lateinit var tracer: AppTracer

    override fun onStart() {
        super.onStart()
        screenLogger.pageStart(this.javaClass.simpleName, this.javaClass.name)
    }

    override fun onStop() {
        super.onStop()
        screenLogger.pageEnd(this.javaClass.simpleName)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tracer.event("Navigation", mapOf("screen" to this.javaClass.name))

        onSettingContent(savedInstanceState)

        setContent {
            AppTheme {
                ScreenContent()
            }
        }

//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { view, insets ->
//            val bottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
//            view.updatePadding(bottom = bottom)
//            insets
//        }
    }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(
            AppLanguageHelper.changeLanguage(
                newBase ?: this.applicationContext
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

    protected open fun onSettingContent(savedInstanceState: Bundle?) {}

    @Composable
    protected abstract fun ScreenContent()
}
