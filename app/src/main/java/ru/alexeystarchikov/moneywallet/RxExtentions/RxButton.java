package ru.alexeystarchikov.moneywallet.RxExtentions;

import android.widget.Button;

import io.reactivex.Observable;

public class RxButton {

    public static Observable<Object> clickEvents(Button button) {
        return Observable.create(s -> {
            button.setOnClickListener(view -> s.onNext(new Object()));
        });
    }

}
