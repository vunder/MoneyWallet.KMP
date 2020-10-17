package ru.alexeystarchikov.moneywallet.RxExtentions

import android.text.Editable
import android.text.TextWatcher
import android.widget.TextView
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.subjects.PublishSubject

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
