package ru.alexeystarchikov.moneywallet.rxExtensions

import android.text.Editable
import android.text.TextWatcher
import android.widget.TextView
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.receiveAsFlow

fun TextView.textChangesFlow(): Flow<String> {
    val channel = Channel<String>()

    val textWatcher: TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}
        override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
            if (channel.trySend(this@textChangesFlow.text.toString()).isFailure)
                this@textChangesFlow.removeTextChangedListener(this)
        }

        override fun afterTextChanged(editable: Editable) {}
    }

    this@textChangesFlow.addTextChangedListener(textWatcher)

    return channel.receiveAsFlow().onCompletion {
        this@textChangesFlow.removeTextChangedListener(textWatcher)
    }
}
