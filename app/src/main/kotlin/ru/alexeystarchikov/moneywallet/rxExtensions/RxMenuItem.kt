package ru.alexeystarchikov.moneywallet.rxExtensions

import android.view.MenuItem
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.ObservableEmitter

object RxMenuItem {
    @JvmStatic
    fun menuClickEvents(menuItem: MenuItem): Observable<MenuItem> {
        return Observable.create { s: ObservableEmitter<MenuItem> ->
            menuItem.setOnMenuItemClickListener { v: MenuItem ->
                s.onNext(v)
                true
            }
        }
                .doOnDispose { menuItem.setOnMenuItemClickListener(null) }
    }
}
