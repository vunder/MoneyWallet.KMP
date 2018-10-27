package ru.alexeystarchikov.moneywallet.Preferences;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.preference.DialogPreference;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.SparseBooleanArray;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import javax.inject.Inject;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.observers.DisposableObserver;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;

public class SyncSubscribersPreference extends DialogPreference {

    public SyncSubscribersPreference(Context context, AttributeSet attrs) {
        super(context, attrs);

        setDialogLayoutResource(R.layout.dialog_pref_sync);

        ((App)((Activity)getContext()).getApplication()).getAppComponent().inject(this);
    }

    private List<String> mSubscribers = new ArrayList<>();
    private SparseBooleanArray mCheckedItems;
    private String mDeviceName;
    @Inject
    OneDriveClientWrapper mWrapper;

    public String getValue() {
        return getPersistedString("");
    }

    void setDeviceName(String value) {
        mDeviceName = value;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (which == DialogInterface.BUTTON_POSITIVE && mCheckedItems != null) {
            List<String> items = new ArrayList<>();
            for (int i = 0; i < mCheckedItems.size(); ++i) {
                if (mCheckedItems.valueAt(i)) {
                    items.add(mSubscribers.get(mCheckedItems.keyAt(i)));
                }
            }
            String value = TextUtils.join(",", items);
            persistString(value);
        }
        super.onClick(dialog, which);
    }

    private List<String> getItems() {
        String value = getPersistedString("");
        List<String> list = new ArrayList<>();
        Collections.addAll(list, value.split(Pattern.quote(",")));
        return list;
    }

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_multiple_choice);
        mSubscribers.clear();
        mWrapper
                .getSubscribers()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribeWith(new DisposableObserver<String>() {
                        @Override
                        public void onNext(String s) {
                            if (!s.equals(mDeviceName)) {
                                mSubscribers.add(s);
                                adapter.add(s);
                            }
                        }

                        @Override
                        public void onError(Throwable e) {
                            view.findViewById(R.id.sync_dialog_progressBar).setVisibility(View.GONE);
                        }

                        @Override
                        public void onComplete() {
                            ListView listView = view.findViewById(R.id.sync_dialog_subscribers_list);
                            listView.setAdapter(adapter);
                            for (String item : getItems()) {
                                int pos = mSubscribers.indexOf(item);
                                if (pos > -1) {
                                    listView.setItemChecked(pos, true);
                                }
                            }
                            mCheckedItems = listView.getCheckedItemPositions();
                            listView.setOnItemClickListener((adapterView, v, position, id) -> mCheckedItems = listView.getCheckedItemPositions());

                            view.findViewById(R.id.sync_dialog_progressBar).setVisibility(View.GONE);
                        }
                    }
                );
    }

}
