package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.SparseBooleanArray;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.preference.DialogPreference;
import androidx.preference.PreferenceDialogFragmentCompat;
import androidx.preference.PreferenceManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import javax.inject.Inject;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.observers.DisposableObserver;
import io.reactivex.rxjava3.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SharedDataSubscribersPreferenceDialogFragmentCompat extends PreferenceDialogFragmentCompat {

    static SharedDataSubscribersPreferenceDialogFragmentCompat newInstance(String key) {
        final SharedDataSubscribersPreferenceDialogFragmentCompat fragment = new SharedDataSubscribersPreferenceDialogFragmentCompat();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);

        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) (getActivity()).getApplication()).getAppComponent().inject(this);
        }
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    private List<String> mSubscribers = new ArrayList<>();
    private SparseBooleanArray mCheckedItems;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    @Inject
    OneDriveClientWrapper mWrapper;

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        if (getContext() == null)
            return;

        final String deviceName = PreferenceManager.getDefaultSharedPreferences(getContext()).getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "");
        if (StringUtils.isEmpty(deviceName))
            return;

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_multiple_choice);
        mSubscribers.clear();
        mCompositeDisposable.add(
                mWrapper
                        .getSubscribers()
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeWith(new DisposableObserver<String>() {
                                           @Override
                                           public void onNext(String s) {
                                               if (!s.equals(deviceName)) {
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
                        )
        );
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        if (positiveResult && mCheckedItems != null) {
            List<String> items = new ArrayList<>();
            for (int i = 0; i < mCheckedItems.size(); ++i) {
                if (mCheckedItems.valueAt(i)) {
                    items.add(mSubscribers.get(mCheckedItems.keyAt(i)));
                }
            }
            String value = TextUtils.join(",", items);
            DialogPreference preference = getPreference();
            if (preference instanceof SharedDataSubscribersPreference) {
                SharedDataSubscribersPreference syncPreference = (SharedDataSubscribersPreference) preference;
                if (syncPreference.callChangeListener(value)) {
                    syncPreference.setValue(value);
                    getPreference().setSummary(value);
                }
            }
        }
    }

    private List<String> getItems() {
        String value = ((SharedDataSubscribersPreference) getPreference()).getValue();
        List<String> list = new ArrayList<>();
        Collections.addAll(list, value.split(Pattern.quote(",")));
        return list;
    }
}
