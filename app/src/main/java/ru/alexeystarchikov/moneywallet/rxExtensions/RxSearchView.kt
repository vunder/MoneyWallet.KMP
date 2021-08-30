package ru.alexeystarchikov.moneywallet.rxExtensions

import androidx.appcompat.widget.SearchView
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

fun SearchView.queryTextChangeFlow(): Flow<String> {
    val channel = Channel<String>()
    setOnQueryTextListener(object : SearchView.OnQueryTextListener {
        override fun onQueryTextSubmit(query: String): Boolean {
            if (channel.trySend(query).isFailure)
                this@queryTextChangeFlow.setOnQueryTextListener(null)
            return true
        }

        override fun onQueryTextChange(newText: String): Boolean {
            if (channel.trySend(newText).isFailure)
                this@queryTextChangeFlow.setOnQueryTextListener(null)
            return true
        }
    })
    return channel.receiveAsFlow().onCompletion {
        this@queryTextChangeFlow.setOnQueryTextListener(null)
    }
}
