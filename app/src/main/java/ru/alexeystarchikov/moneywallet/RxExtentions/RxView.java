package ru.alexeystarchikov.moneywallet.RxExtentions;

import android.view.View;

import io.reactivex.rxjava3.core.Observable;

public class RxView {

    public static Observable<Object> clickEvents(View view) {
        return Observable.create(s ->
                view.setOnClickListener(v -> s.onNext(new Object()))
        ).doOnDispose(() -> view.setOnClickListener(null));
    }

}
