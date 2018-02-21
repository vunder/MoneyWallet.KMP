package ru.alexeystarchikov.moneywallet;

import android.support.design.widget.TextInputEditText;
import android.support.v7.widget.SearchView;
import android.text.Editable;
import android.text.TextWatcher;

import io.reactivex.Observable;

public class RxObservable {

    public static Observable<String> fromView(SearchView searchView) {
        return Observable.create(o -> {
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
    }

    static Observable<String> fromTextInputEditText(TextInputEditText textInputEditText) {
        return Observable.create(o -> {
            textInputEditText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

                }

                @Override
                public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                    o.onNext(textInputEditText.getText().toString());
                }

                @Override
                public void afterTextChanged(Editable editable) {

                }
            });
        });
    }

}
