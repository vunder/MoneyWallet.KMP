package ru.alexeystarchikov.moneywallet.RxExtentions;

import android.view.MenuItem;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.ObservableEmitter;

public class RxMenuItem {
    public static Observable<MenuItem> menuClickEvents(MenuItem menuItem) {
        return Observable.create((ObservableEmitter<MenuItem> s) -> menuItem.setOnMenuItemClickListener(v -> {
            s.onNext(v);
            return true;
        }))
                .doOnDispose(() -> menuItem.setOnMenuItemClickListener(null));
    }
}
