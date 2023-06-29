package ru.alexeystarchikov.moneywallet.rxExtensions

import android.util.Log
import androidx.appcompat.widget.SearchView
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*

fun SearchView.queryTextChangeFlow(): Flow<String> = callbackFlow {
    setOnQueryTextListener(object : SearchView.OnQueryTextListener {
        override fun onQueryTextSubmit(query: String): Boolean {
            val sendResult = trySend(query)
            if (sendResult.isFailure)
                Log.d("queryTextChangeFlow", "Was not able to send text changes '$query'")
            return true
        }

        override fun onQueryTextChange(newText: String): Boolean {
            val sendResult = trySend(newText)
            if (sendResult.isFailure)
                Log.d("queryTextChangeFlow", "Was not able to send text changes '$newText'")
            return true
        }
    })
    awaitClose {
        this@queryTextChangeFlow.setOnQueryTextListener(null)
    }
}
