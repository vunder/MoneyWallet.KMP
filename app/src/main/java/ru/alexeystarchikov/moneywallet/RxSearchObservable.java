package ru.alexeystarchikov.moneywallet;

import android.support.v7.widget.SearchView;

import io.reactivex.Observable;

public class RxSearchObservable {

    public static Observable<String> fromView(SearchView searchView) {
        final Observable<String> observable = Observable.create(o -> {

            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    o.onComplete();
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    o.onNext(newText);
                    return true;
                }
            });
        });

        return observable;
    }

}
