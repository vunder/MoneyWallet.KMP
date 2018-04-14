package ru.alexeystarchikov.moneywallet.RxExtentions;

import android.support.v7.widget.SearchView;

import io.reactivex.Observable;

public class RxSearchView {

    public static Observable<String> queryTextChangeEvents(SearchView searchView) {
        return Observable.<String>create(o -> {
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    o.onNext(query);
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    o.onNext(newText);
                    return true;
                }
            });
        }).doOnDispose(() -> searchView.setOnQueryTextListener(null));
    }

}
