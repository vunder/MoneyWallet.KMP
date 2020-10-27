package ru.alexeystarchikov.moneywallet.rxExtensions

import androidx.appcompat.widget.SearchView
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.ObservableEmitter

object RxSearchView {
    @JvmStatic
    fun queryTextChangeEvents(searchView: SearchView): Observable<String> {
        return Observable.create { o: ObservableEmitter<String> ->
            searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String): Boolean {
                    o.onNext(query)
                    return@onQueryTextSubmit true
                }

                override fun onQueryTextChange(newText: String): Boolean {
                    o.onNext(newText)
                    return@onQueryTextChange true
                }
            })
        }.doOnDispose { searchView.setOnQueryTextListener(null) }
    }
}
