package ru.alexeystarchikov.moneywallet.helpers

import android.widget.TextView
import androidx.appcompat.widget.SearchView
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow

suspend fun TextView.collectLatestChange(collector: suspend (String) -> Unit) =
    this.textChangesFlow()
        .debounce(Settings.SEARCH_DELAY)
        .distinctUntilChanged()
        .collectLatest(collector)

suspend fun SearchView.collectLatestChange(collector: suspend (String) -> Unit) =
    this.queryTextChangeFlow()
        .debounce(Settings.SEARCH_DELAY)
        .distinctUntilChanged()
        .collectLatest(collector)
