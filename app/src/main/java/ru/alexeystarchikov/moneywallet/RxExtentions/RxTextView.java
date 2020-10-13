package ru.alexeystarchikov.moneywallet.RxExtentions;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.PublishSubject;

public class RxTextView {

    public static Observable<String> textChanges(TextView textView) {
        PublishSubject<String> subject = PublishSubject.create();
        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                subject.onNext(textView.getText().toString());
            }

            @Override
            public void afterTextChanged(Editable editable) {

            }
        };
        textView.addTextChangedListener(textWatcher);
        return subject.doOnDispose(() -> textView.removeTextChangedListener(textWatcher));
    }

}
