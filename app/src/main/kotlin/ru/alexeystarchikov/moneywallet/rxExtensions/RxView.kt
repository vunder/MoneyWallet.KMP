package ru.alexeystarchikov.moneywallet.rxExtensions

import android.view.View
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.ObservableEmitter

object RxView {
    @JvmStatic
    fun clickEvents(view: View): Observable<View> {
        return Observable.create { s: ObservableEmitter<View> -> view.setOnClickListener { s.onNext(it) } }.doOnDispose { view.setOnClickListener(null) }
    }
}
