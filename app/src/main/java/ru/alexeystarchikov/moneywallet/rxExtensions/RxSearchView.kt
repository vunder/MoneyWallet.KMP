package ru.alexeystarchikov.moneywallet.rxExtensions

import androidx.appcompat.widget.SearchView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

fun SearchView.queryTextChangeFlow(scope: CoroutineScope): Flow<String> {
    val channel = Channel<String>()
    setOnQueryTextListener(object : SearchView.OnQueryTextListener {
        override fun onQueryTextSubmit(query: String): Boolean {
            scope.launch {
                try {
                    channel.send(query)
                } catch (ignored: CancellationException) {
                    this@queryTextChangeFlow.setOnQueryTextListener(null)
                }
            }
            return true
        }

        override fun onQueryTextChange(newText: String): Boolean {
            scope.launch {
                try {
                    channel.send(newText)
                } catch (ignored: CancellationException) {
                    this@queryTextChangeFlow.setOnQueryTextListener(null)
                }
            }
            return true
        }
    })
    return channel.receiveAsFlow().onCompletion {
        this@queryTextChangeFlow.setOnQueryTextListener(null)
    }
}
