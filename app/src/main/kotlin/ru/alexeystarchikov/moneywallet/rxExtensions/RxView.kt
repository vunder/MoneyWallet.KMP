package ru.alexeystarchikov.moneywallet.rxExtensions

import android.view.View
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.ObservableEmitter

object RxView {
    @JvmStatic
    fun clickEvents(view: View): Observable<Any?> {
        return Observable.create { s: ObservableEmitter<Any?> -> view.setOnClickListener { s.onNext(Any()) } }.doOnDispose { view.setOnClickListener(null) }
    }
}
