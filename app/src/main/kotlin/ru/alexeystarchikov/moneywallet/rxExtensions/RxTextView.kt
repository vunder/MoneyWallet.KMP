package ru.alexeystarchikov.moneywallet.rxExtensions

import android.text.Editable
import android.text.TextWatcher
import android.widget.TextView
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.subjects.PublishSubject
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

object RxTextView {
    @JvmStatic
    fun textChanges(textView: TextView): Observable<String> {
        val subject = PublishSubject.create<String>()
        val textWatcher: TextWatcher = object : TextWatcher {
            override fun beforeTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}
            override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
                subject.onNext(textView.text.toString())
            }

            override fun afterTextChanged(editable: Editable) {}
        }
        textView.addTextChangedListener(textWatcher)
        return subject.doOnDispose { textView.removeTextChangedListener(textWatcher) }
    }
}

fun TextView.textChangesFlow(): Flow<String> {
    val channel = Channel<String>()

    val textWatcher: TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {}
        override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
            GlobalScope.launch {
                channel.send(this@textChangesFlow.text.toString())
            }
        }

        override fun afterTextChanged(editable: Editable) {}
    }

    return channel.receiveAsFlow().onCompletion {
        this@textChangesFlow.removeTextChangedListener(textWatcher)
    }
}
