package ru.alexeystarchikov.moneywallet.rxExtensions

import androidx.appcompat.widget.SearchView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

fun SearchView.queryTextChangeEvents(): Flow<String> {
    val channel = Channel<String>()
    setOnQueryTextListener(object : SearchView.OnQueryTextListener {
        override fun onQueryTextSubmit(query: String): Boolean {
            GlobalScope.launch {
                try {
                    channel.send(query)
                } catch (ignored: CancellationException) {
                    this@queryTextChangeEvents.setOnQueryTextListener(null)
                }
            }
            return true
        }

        override fun onQueryTextChange(newText: String): Boolean {
            GlobalScope.launch {
                try {
                    channel.send(newText)
                } catch (ignored: CancellationException) {
                    this@queryTextChangeEvents.setOnQueryTextListener(null)
                }
            }
            return true
        }
    })
    return channel.receiveAsFlow().onCompletion {
        this@queryTextChangeEvents.setOnQueryTextListener(null)
    }
}
