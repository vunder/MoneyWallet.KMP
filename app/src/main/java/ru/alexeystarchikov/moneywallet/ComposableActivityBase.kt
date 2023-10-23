package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

abstract class ComposableActivityBase : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setContent {
            AppTheme {
                ScreenContent()
            }
        }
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

    @Composable
    protected abstract fun ScreenContent()
}