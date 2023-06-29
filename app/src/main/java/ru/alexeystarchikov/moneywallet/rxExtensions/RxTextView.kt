package ru.alexeystarchikov.moneywallet.rxExtensions

import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.widget.TextView
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

fun TextView.textChangesFlow(): Flow<String> = callbackFlow {
    val textWatcher: TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}
        override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
            val sendResult = trySend(this@textChangesFlow.text.toString())
            if (sendResult.isFailure)
                Log.d(
                    "textChangesFlow",
                    "Was not able to send text changes '$charSequence'"
                )
        }

        override fun afterTextChanged(editable: Editable) {}
    }

    this@textChangesFlow.addTextChangedListener(textWatcher)

    awaitClose {
        this@textChangesFlow.removeTextChangedListener(textWatcher)
    }
}
